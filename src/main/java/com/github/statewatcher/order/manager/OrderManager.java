package com.github.statewatcher.order.manager;

import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderStatus;
import com.github.statewatcher.order.observer.IObserver;
import com.github.statewatcher.order.observer.OrderEvent;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class OrderManager implements IObserver {
    private static final int DEFAULT_MAX_ACTIVE_ORDERS = 5;

    private final Map<Integer, Order> orders = new HashMap<>();
    private final Map<String, Integer> customers = new HashMap<>();
    private BigDecimal turnover = BigDecimal.ZERO;
    private final int maxActiveOrders;

    public OrderManager() {
        this(DEFAULT_MAX_ACTIVE_ORDERS);
    }

    public OrderManager(int maxActiveOrders) {
        if (maxActiveOrders <= 0) {
            throw new IllegalArgumentException("Max active orders must be positive: " + maxActiveOrders);
        }
        this.maxActiveOrders = maxActiveOrders;
    }

    public Order createOrder(String customer, List<Product> items) {
        Objects.requireNonNull(customer, "Customer must not be null");
        int activeOrders = getActiveOrderCount(customer);
        if (activeOrders >= maxActiveOrders) {
            throw new IllegalStateException("Customer " + customer + " already has " + activeOrders + " active orders, limit is " + maxActiveOrders);
        }
        Order order = new Order(customer, items);
        order.subscribe(this);
        orders.put(order.getId(), order);
        customers.put(customer, activeOrders + 1);
        return order;
    }

    public void updateStatus(int orderId, OrderStatus newStatus) {
        Order order = orders.get(orderId);
        if (order == null) {
            throw new IllegalArgumentException("Order not found: " + orderId);
        }
        order.setStatus(newStatus);
    }

    @Override
    public void onOrderEvent(OrderEvent event) {
        Objects.requireNonNull(event, "Event must not be null");
        Order order = orders.get(event.getOrderId());
        if (order == null) {
            throw new IllegalStateException("Event for unknown order: " + event.getOrderId());
        }
        switch (event.getNewStatus()) {
            case PAID -> turnover = turnover.add(order.getTotalPrice());
            case CANCELLED, DELIVERED -> {
                releaseActiveSlot(order.getCustomer());
                order.unsubscribe(this);
            }
            default -> {
            }
        }
    }

    public BigDecimal getTurnover() {
        return turnover;
    }

    public int getCustomerCount() {
        return customers.size();
    }

    public int getActiveOrderCount(String customer) {
        return customers.getOrDefault(customer, 0);
    }

    private void releaseActiveSlot(String customer) {
        int activeOrders = getActiveOrderCount(customer);
        if (activeOrders <= 0) {
            throw new IllegalStateException("Customer " + customer + " has no active orders to release");
        }
        customers.put(customer, activeOrders - 1);
    }
}
