package com.github.statewatcher.order.observer;

import com.github.statewatcher.order.OrderStatus;

import java.time.Instant;
import java.util.Objects;

public class OrderEvent {
    private final int orderId;
    private final OrderStatus oldStatus;
    private final OrderStatus newStatus;
    private final Instant timestamp;

    public OrderEvent(int orderId, OrderStatus oldStatus, OrderStatus newStatus) {
        this.orderId = orderId;
        this.oldStatus = Objects.requireNonNull(oldStatus, "Old status must not be null");
        this.newStatus = Objects.requireNonNull(newStatus, "New status must not be null");
        this.timestamp = Instant.now();
    }

    public int getOrderId() {
        return orderId;
    }

    public OrderStatus getOldStatus() {
        return oldStatus;
    }

    public OrderStatus getNewStatus() {
        return newStatus;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    @Override
    public String toString() {
        return "OrderEvent{order #" + orderId + ": " + oldStatus + " -> " + newStatus + " at " + timestamp + "}";
    }
}
