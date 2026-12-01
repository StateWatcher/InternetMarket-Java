package com.github.statewatcher.shop.mediator;

import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderItem;
import com.github.statewatcher.order.OrderStatus;
import com.github.statewatcher.order.delivery.Delivery;
import com.github.statewatcher.order.discount.Discount;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.warehouse.Warehouse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class OrderMediator {
    private final Warehouse warehouse;
    private final OrderManager orderManager;
    private final Map<Integer, Map<Integer, Integer>> orderReservations = new HashMap<>();

    public OrderMediator(Warehouse warehouse, OrderManager orderManager) {
        this.warehouse = Objects.requireNonNull(warehouse, "Warehouse must not be null");
        this.orderManager = Objects.requireNonNull(orderManager, "OrderManager must not be null");
    }

    public Order createOrder(String customer, Map<Integer, Integer> productQuantities, Delivery delivery, List<Discount> discounts) {
        Objects.requireNonNull(customer, "Customer must not be null");
        if (customer.isBlank()) {
            throw new IllegalArgumentException("Customer name must not be blank");
        }
        Objects.requireNonNull(productQuantities, "Order items must not be null");
        if (productQuantities.isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }
        Objects.requireNonNull(delivery, "Delivery must not be null");

        List<OrderItem> items = new ArrayList<>();
        for (Map.Entry<Integer, Integer> entry : productQuantities.entrySet()) {
            int productId = entry.getKey();
            int quantity = entry.getValue();
            if (quantity <= 0) {
                throw new IllegalArgumentException("Ordered quantity must be positive for product #" + productId);
            }
            Product product = warehouse.findById(productId).orElseThrow(() -> new IllegalArgumentException("Product not found in warehouse: #" + productId));
            int available = warehouse.getAvailableQuantity(productId);
            if (available < quantity) {
                throw new IllegalStateException("Not enough stock for product #" + productId + " (" + product.getName() + "): available " + available + ", requested " + quantity);
            }
            items.add(new OrderItem(product, quantity));
        }

        Order order = new Order(customer, items);
        delivery.assignTo(order);
        if (discounts != null) {
            for (Discount discount : discounts) {
                order.applyDiscount(discount);
            }
        }

        List<Map.Entry<Integer, Integer>> reservedSoFar = new ArrayList<>();
        try {
            for (Map.Entry<Integer, Integer> entry : productQuantities.entrySet()) {
                warehouse.reserve(entry.getKey(), entry.getValue());
                reservedSoFar.add(entry);
            }
            orderManager.registerOrder(order);
        } catch (RuntimeException e) {
            for (Map.Entry<Integer, Integer> reserved : reservedSoFar) {
                warehouse.releaseReserve(reserved.getKey(), reserved.getValue());
            }
            throw e;
        }

        orderReservations.put(order.getId(), new LinkedHashMap<>(productQuantities));
        return order;
    }

    public Order confirmPayment(int orderId) {
        Order order = getRequiredOrder(orderId);
        orderManager.updateStatus(orderId, OrderStatus.PAID);
        return order;
    }

    public Order shipOrder(int orderId) {
        Order order = getRequiredOrder(orderId);
        if (order.getStatus() != OrderStatus.PAID) {
            throw new IllegalStateException("Only PAID order can be shipped, current status: " + order.getStatus());
        }
        Delivery delivery = order.getDelivery();
        if (delivery == null || !delivery.isAvailable(order)) {
            throw new IllegalStateException("Delivery is not available for order #" + orderId);
        }
        Map<Integer, Integer> reserved = orderReservations.get(orderId);
        if (reserved != null) {
            for (Map.Entry<Integer, Integer> entry : reserved.entrySet()) {
                warehouse.commitReserve(entry.getKey(), entry.getValue());
            }
            orderReservations.remove(orderId);
        }
        orderManager.updateStatus(orderId, OrderStatus.SHIPPED);
        return order;
    }

    public Order deliverOrder(int orderId) {
        Order order = getRequiredOrder(orderId);
        orderManager.updateStatus(orderId, OrderStatus.DELIVERED);
        return order;
    }

    public Order cancelOrder(int orderId) {
        Order order = getRequiredOrder(orderId);
        if (!order.getStatus().canTransitionTo(OrderStatus.CANCELLED)) {
            throw new IllegalStateException("Order #" + orderId + " cannot be cancelled from status " + order.getStatus());
        }
        Map<Integer, Integer> reserved = orderReservations.remove(orderId);
        if (reserved != null) {
            for (Map.Entry<Integer, Integer> entry : reserved.entrySet()) {
                warehouse.releaseReserve(entry.getKey(), entry.getValue());
            }
        }
        orderManager.updateStatus(orderId, OrderStatus.CANCELLED);
        return order;
    }

    private Order getRequiredOrder(int orderId) {
        return orderManager.findById(orderId).orElseThrow(() -> new IllegalArgumentException("Order not found: #" + orderId));
    }
}
