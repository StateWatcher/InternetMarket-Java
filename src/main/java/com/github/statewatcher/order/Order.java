package com.github.statewatcher.order;

import com.github.statewatcher.attribute.Price;
import com.github.statewatcher.order.delivery.Delivery;
import com.github.statewatcher.order.discount.Discount;
import com.github.statewatcher.order.observer.IObservable;
import com.github.statewatcher.order.observer.IObserver;
import com.github.statewatcher.order.observer.OrderEvent;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Order implements IObservable {
    private static int nextId = 0;

    private final int id;
    private final String customer;
    private final List<OrderItem> items = new ArrayList<>();
    private OrderStatus status = OrderStatus.PENDING;
    private Delivery delivery;
    private final List<Discount> discounts = new ArrayList<>();

    private Price itemsPrice = new Price(BigDecimal.ZERO);
    private Price deliveryCost = new Price(BigDecimal.ZERO);
    private Price bonusAmount = new Price(BigDecimal.ZERO);
    private final Instant createdAt;

    private boolean applyingDiscount = false;

    private final List<IObserver> observers = new ArrayList<>();

    public Order(String customer, List<OrderItem> items) {
        this.id = nextId++;
        this.customer = Objects.requireNonNull(customer, "Customer must not be null");
        Objects.requireNonNull(items, "Items must not be null");
        for (OrderItem item : items) {
            appendItem(item);
        }
        this.createdAt = Instant.now();
    }

    private Order(Order other) {
        this.id = nextId++;
        this.customer = other.customer;
        this.items.addAll(other.items);
        this.status = other.status;
        this.delivery = other.delivery;
        this.discounts.addAll(other.discounts);
        this.itemsPrice = other.itemsPrice;
        this.deliveryCost = other.deliveryCost;
        this.bonusAmount = other.bonusAmount;
        this.createdAt = other.createdAt;
    }

    private Order(
            int id,
            String customer,
            List<OrderItem> items,
            OrderStatus status,
            Delivery delivery,
            List<Discount> discounts,
            BigDecimal itemsPrice,
            BigDecimal deliveryCost,
            BigDecimal bonusAmount,
            Instant createdAt) {
        if (id < 0) {
            throw new IllegalArgumentException("Order id must be non-negative: " + id);
        }
        Objects.requireNonNull(customer, "Customer must not be null");
        if (customer.isBlank()) {
            throw new IllegalArgumentException("Customer must not be blank");
        }
        Objects.requireNonNull(items, "Items must not be null");
        Objects.requireNonNull(status, "Status must not be null");
        Objects.requireNonNull(discounts, "Discounts must not be null");
        Objects.requireNonNull(itemsPrice, "Items price must not be null");
        Objects.requireNonNull(deliveryCost, "Delivery cost must not be null");
        Objects.requireNonNull(bonusAmount, "Bonus amount must not be null");
        Objects.requireNonNull(createdAt, "Created timestamp must not be null");

        this.id = id;
        if (id >= nextId) {
            nextId = id + 1;
        }
        this.customer = customer;
        for (OrderItem item : items) {
            this.items.add(Objects.requireNonNull(item, "Order item must not be null"));
        }
        this.status = status;
        this.delivery = delivery;
        for (Discount discount : discounts) {
            this.discounts.add(Objects.requireNonNull(discount, "Discount must not be null"));
        }
        this.itemsPrice = new Price(itemsPrice);
        this.deliveryCost = new Price(deliveryCost);
        this.bonusAmount = new Price(bonusAmount);
        this.createdAt = createdAt;
    }

    public static Order restore(
            int id,
            String customer,
            List<OrderItem> items,
            OrderStatus status,
            Delivery delivery,
            List<Discount> discounts,
            BigDecimal itemsPrice,
            BigDecimal deliveryCost,
            BigDecimal bonusAmount,
            Instant createdAt) {
        return new Order(id, customer, items, status, delivery, discounts, itemsPrice, deliveryCost, bonusAmount, createdAt);
    }

    public Order deepCopy() {
        return new Order(this);
    }

    public void addItem(OrderItem item) {
        ensurePending();
        ensureNoDiscountsApplied();
        appendItem(item);
    }

    public void addItem(Product product, int quantity) {
        addItem(new OrderItem(product, quantity));
    }

    public boolean removeItem(int productId) {
        ensurePending();
        ensureNoDiscountsApplied();
        boolean removed = false;
        for (int i = items.size() - 1; i >= 0; i--) {
            OrderItem item = items.get(i);
            if (item.product().getId() == productId) {
                items.remove(i);
                itemsPrice = new Price(itemsPrice.getValue().subtract(item.getTotalPrice()));
                removed = true;
            }
        }
        return removed;
    }

    public void setDelivery(Delivery delivery) {
        ensurePending();
        ensureNoDiscountsApplied();
        Objects.requireNonNull(delivery, "Delivery must not be null");
        Price newDeliveryCost = new Price(delivery.getCost(this));
        this.delivery = delivery;
        this.deliveryCost = newDeliveryCost;
    }

    public BigDecimal applyDiscount(Discount discount) {
        ensurePending();
        Objects.requireNonNull(discount, "Discount must not be null");
        if (discounts.contains(discount)) {
            throw new IllegalStateException("Discount is already applied to order " + id);
        }
        if (applyingDiscount) {
            throw new IllegalStateException("Cannot apply a discount while another one is being applied");
        }
        applyingDiscount = true;
        try {
            discount.apply(this);
        } finally {
            applyingDiscount = false;
        }
        discounts.add(discount);
        return getTotalPrice();
    }

    public void setStatus(OrderStatus newStatus) {
        Objects.requireNonNull(newStatus, "Status must not be null");
        if (!status.canTransitionTo(newStatus)) {
            throw new IllegalStateException("Order " + id + " cannot change status from " + status + " to " + newStatus);
        }
        OrderStatus oldStatus = status;
        status = newStatus;
        notifyObservers(new OrderEvent(id, oldStatus, newStatus));
    }

    @Override
    public void subscribe(IObserver observer) {
        Objects.requireNonNull(observer, "Observer must not be null");
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    @Override
    public void unsubscribe(IObserver observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(OrderEvent event) {
        Objects.requireNonNull(event, "Event must not be null");
        RuntimeException firstError = null;
        for (IObserver observer : new ArrayList<>(observers)) {
            try {
                observer.onOrderEvent(event);
            } catch (RuntimeException e) {
                if (firstError == null){
                    firstError = e;
                } else if (firstError != e) {
                    firstError.addSuppressed(e);
                }
            }
        }
        if (firstError != null) {
            throw firstError;
        }
    }

    public void addItemUnchecked(OrderItem item) {
        ensureApplyingDiscount();
        appendItem(item);
    }

    public void setItemsPrice(BigDecimal newItemsPrice) {
        ensureApplyingDiscount();
        this.itemsPrice = new Price(newItemsPrice);
    }

    public void setDeliveryCost(BigDecimal newDeliveryCost) {
        ensureApplyingDiscount();
        this.deliveryCost = new Price(newDeliveryCost);
    }

    public void addBonus(BigDecimal amount) {
        ensureApplyingDiscount();
        this.bonusAmount = new Price(bonusAmount.getValue().add(amount));
    }

    public int getId() {
        return id;
    }

    public String getCustomer() {
        return customer;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public Delivery getDelivery() {
        return delivery;
    }

    public List<OrderItem> getItems() {
        return Collections.unmodifiableList(items);
    }

    public List<Discount> getDiscounts() {
        return Collections.unmodifiableList(discounts);
    }

    public BigDecimal getItemsPrice() {
        return itemsPrice.getValue();
    }

    public BigDecimal getDeliveryCost() {
        return deliveryCost.getValue();
    }

    public BigDecimal getBonusAmount() {
        return bonusAmount.getValue();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public BigDecimal getTotalPrice() {
        return getItemsPrice().add(getDeliveryCost());
    }

    public double getTotalWeight() {
        double total = 0;
        for (OrderItem item : items) {
            total += item.getTotalWeight();
        }
        return total;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Order other)) {
            return false;
        }
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Заказ #").append(id).append(" [").append(status).append("], клиент: ").append(customer).append('\n');
        for (OrderItem item : items) {
            sb.append("  - ").append(item.product().getName()).append(" x").append(item.quantity()).append(" = ").append(item.getTotalPrice()).append('\n');
        }
        sb.append("  товары: ").append(getItemsPrice());
        sb.append(", доставка: ").append(getDeliveryCost());
        if (delivery != null) {
            sb.append(" (").append(delivery.getEstimatedTime()).append(')');
        }
        sb.append(", итого: ").append(getTotalPrice());
        sb.append(", бонусы: ").append(getBonusAmount());
        sb.append(", скидок: ").append(discounts.size());
        return sb.toString();
    }

    private void appendItem(OrderItem item) {
        Objects.requireNonNull(item, "Order item must not be null");
        boolean merged = false;
        for (int i = 0; i < items.size(); i++) {
            OrderItem existing = items.get(i);
            if (existing.product().equals(item.product())
                    && existing.unitPrice().getValue().compareTo(item.unitPrice().getValue()) == 0) {
                items.set(i, new OrderItem(existing.product(), existing.quantity() + item.quantity(), existing.unitPrice()));
                merged = true;
                break;
            }
        }
        if (!merged) {
            items.add(item);
        }
        itemsPrice = new Price(itemsPrice.getValue().add(item.getTotalPrice()));
    }

    private void ensureApplyingDiscount() {
        if (!applyingDiscount) {
            throw new IllegalStateException("This operation is allowed only while a discount is being applied");
        }
    }

    private void ensurePending() {
        if (status != OrderStatus.PENDING) {
            throw new IllegalStateException("Order " + id + " can be modified only in PENDING status, current: " + status);
        }
    }

    private void ensureNoDiscountsApplied() {
        if (!discounts.isEmpty()) {
            throw new IllegalStateException("Order " + id + " is locked: discounts are already applied");
        }
    }
}
