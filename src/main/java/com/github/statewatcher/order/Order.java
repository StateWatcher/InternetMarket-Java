package com.github.statewatcher.order;

import com.github.statewatcher.attribute.Price;
import com.github.statewatcher.order.delivery.Delivery;
import com.github.statewatcher.order.discount.Discount;
import com.github.statewatcher.order.observer.IObservable;
import com.github.statewatcher.order.observer.IObserver;
import com.github.statewatcher.order.observer.OrderEvent;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class Order implements IObservable {
    private static int nextId = 0;

    private final int id;
    private final String customer;
    private final List<Product> items = new ArrayList<>();
    private OrderStatus status = OrderStatus.PENDING;
    private Delivery delivery;
    private final List<Discount> discounts = new ArrayList<>();

    private Price itemsPrice = new Price(BigDecimal.ZERO);
    private Price deliveryCost = new Price(BigDecimal.ZERO);
    private Price bonusAmount = new Price(BigDecimal.ZERO);

    private boolean applyingDiscount = false;

    private final List<IObserver> observers = new ArrayList<>();

    public Order(String customer, List<Product> items) {
        this.id = nextId++;
        this.customer = Objects.requireNonNull(customer, "Customer must not be null");
        Objects.requireNonNull(items, "Items must not be null");
        for (Product product : items) {
            addItem(product);
        }
    }

    private Order(Order other) {
        this.id = nextId++;
        this.customer = other.customer;
        for (Product product : other.items) {
            this.items.add(product.clone());
        }
        this.status = other.status;
        this.delivery = other.delivery;
        this.discounts.addAll(other.discounts);
        this.itemsPrice = other.itemsPrice;
        this.deliveryCost = other.deliveryCost;
        this.bonusAmount = other.bonusAmount;
    }

    public Order deepCopy() {
        return new Order(this);
    }

    public void addItem(Product product) {
        ensurePending();
        ensureNoDiscountsApplied();
        Objects.requireNonNull(product, "Product must not be null");
        appendItem(product);
    }

    public boolean removeItem(int productId) {
        ensurePending();
        ensureNoDiscountsApplied();
        for (int i = 0; i < items.size(); i++) {
            Product product = items.get(i);
            if (product.getId() == productId) {
                items.remove(i);
                itemsPrice = new Price(itemsPrice.getValue().subtract(product.getTotalPrice()));
                return true;
            }
        }
        return false;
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
        for (IObserver observer : new ArrayList<>(observers)) {
            observer.onOrderEvent(event);
        }
    }

    public void addItemUnchecked(Product product) {
        ensureApplyingDiscount();
        Objects.requireNonNull(product, "Product must not be null");
        appendItem(product);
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

    public List<Product> getItems() {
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

    public BigDecimal getTotalPrice() {
        return getItemsPrice().add(getDeliveryCost());
    }

    public double getTotalWeight() {
        double total = 0;
        for (Product product : items) {
            total += product.getTotalWeight();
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
        for (Product product : items) {
            sb.append("  - ").append(product.getName()).append(" x").append(product.getQuantity()).append(" = ").append(product.getTotalPrice()).append('\n');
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

    private void appendItem(Product product) {
        items.add(product);
        itemsPrice = new Price(itemsPrice.getValue().add(product.getTotalPrice()));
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
