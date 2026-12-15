package com.github.statewatcher.order.manager;

import com.github.statewatcher.logging.ILogger;
import com.github.statewatcher.logging.LogEvent;
import com.github.statewatcher.logging.LogLevel;
import com.github.statewatcher.logging.LogSource;
import com.github.statewatcher.logging.logger.NullLogger;
import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderItem;
import com.github.statewatcher.order.OrderStatus;
import com.github.statewatcher.order.observer.IObserver;
import com.github.statewatcher.order.observer.OrderEvent;

import java.math.BigDecimal;
import java.util.*;

public class OrderManager implements IObserver {
    private static final int DEFAULT_MAX_ACTIVE_ORDERS = 5;

    private final Map<Integer, Order> orders = new HashMap<>();
    private final Map<String, Integer> customers = new HashMap<>();
    private BigDecimal turnover = BigDecimal.ZERO;
    private int maxActiveOrders;
    private ILogger logger = new NullLogger();

    public OrderManager() {
        this(DEFAULT_MAX_ACTIVE_ORDERS);
    }

    public OrderManager(int maxActiveOrders) {
        if (maxActiveOrders <= 0) {
            throw new IllegalArgumentException("Max active orders must be positive: " + maxActiveOrders);
        }
        this.maxActiveOrders = maxActiveOrders;
    }

    public void setLogger(ILogger logger) {
        this.logger = Objects.requireNonNull(logger, "Logger must not be null");
    }

    public int getMaxActiveOrders() {
        return maxActiveOrders;
    }

    public void setMaxActiveOrders(int maxActiveOrders) {
        if (maxActiveOrders <= 0) {
            throw new IllegalArgumentException("Max active orders must be positive: " + maxActiveOrders);
        }
        this.maxActiveOrders = maxActiveOrders;
    }

    public void restoreOrders(List<Order> restoredOrders) {
        Objects.requireNonNull(restoredOrders, "Restored orders must not be null");
        if (!orders.isEmpty()) {
            throw new IllegalStateException("Cannot restore orders into a non-empty OrderManager");
        }
        for (Order order : restoredOrders) {
            Objects.requireNonNull(order, "Restored order must not be null");
            if (orders.containsKey(order.getId())) {
                throw new IllegalArgumentException("Duplicate order id in snapshot: " + order.getId());
            }
            orders.put(order.getId(), order);
            String customer = order.getCustomer();
            customers.putIfAbsent(customer, 0);
            OrderStatus status = order.getStatus();
            if (status == OrderStatus.PENDING || status == OrderStatus.PAID || status == OrderStatus.SHIPPED) {
                int activeCount = getActiveOrderCount(customer) + 1;
                if (activeCount > maxActiveOrders) {
                    throw new IllegalArgumentException("Customer " + customer + " exceeds max active orders: "
                            + activeCount + " > " + maxActiveOrders);
                }
                customers.put(customer, activeCount);
                order.subscribe(this);
            }
            if (status == OrderStatus.PAID || status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED) {
                turnover = turnover.add(order.getTotalPrice());
            }
        }
    }

    public Order createOrder(String customer, List<OrderItem> items) {
        Objects.requireNonNull(customer, "Customer must not be null");
        ensureActiveOrderLimit(customer);
        Order order = new Order(customer, items);
        return registerOrder(order);
    }

    public Order registerOrder(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        if (orders.containsKey(order.getId())) {
            throw new IllegalStateException("Order is already registered: " + order.getId());
        }
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new IllegalStateException("Only PENDING orders can be registered, got: " + order.getStatus());
        }
        String customer = order.getCustomer();
        ensureActiveOrderLimit(customer);
        order.subscribe(this);
        orders.put(order.getId(), order);
        customers.put(customer, getActiveOrderCount(customer) + 1);
        logger.log(new LogEvent(LogLevel.INFO, LogSource.ORDER, "Created " + order.toString()
                .replace('\n', ' ')));
        return order;
    }

    public void updateStatus(int orderId, OrderStatus newStatus) {
        Order order = findById(orderId).orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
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
            case CANCELLED -> {
                if (event.getOldStatus() == OrderStatus.PAID) {
                    turnover = turnover.subtract(order.getTotalPrice());
                }
                releaseActiveSlot(order.getCustomer());
                order.unsubscribe(this);
            }
            case DELIVERED -> {
                releaseActiveSlot(order.getCustomer());
                order.unsubscribe(this);
            }
            default -> {
            }
        }
        logger.log(new LogEvent(LogLevel.INFO, LogSource.ORDER, "Order #" + event.getOrderId()
                + ": status changed " + event.getOldStatus() + " -> " + event.getNewStatus()));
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

    public Optional<Order> findById(int orderId) {
        return Optional.ofNullable(orders.get(orderId));
    }

    public List<Order> getOrders() {
        return List.copyOf(orders.values());
    }

    private void ensureActiveOrderLimit(String customer) {
        int activeOrders = getActiveOrderCount(customer);
        if (activeOrders >= maxActiveOrders) {
            throw new IllegalStateException("Customer " + customer + " already has " + activeOrders
                    + " active orders, limit is " + maxActiveOrders);
        }
    }

    private void releaseActiveSlot(String customer) {
        int activeOrders = getActiveOrderCount(customer);
        if (activeOrders <= 0) {
            throw new IllegalStateException("Customer " + customer + " has no active orders to release");
        }
        customers.put(customer, activeOrders - 1);
    }
}
