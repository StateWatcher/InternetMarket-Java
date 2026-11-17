package com.github.statewatcher.order;

public enum OrderStatus {
    PENDING("pending"),
    PAID("paid"),
    SHIPPED("shipped"),
    DELIVERED("delivered"),
    CANCELLED("cancelled");


    private final String value;

    OrderStatus(String value) {
        this.value = value;
    }

    OrderStatus(int value) {
        this.value = String.valueOf(value);
    }

    public String getValue() {
        return value;
    }

    public boolean canTransitionTo(OrderStatus next) {
        return switch (this) {
            case PENDING -> next == PAID || next == CANCELLED;
            case PAID -> next == SHIPPED;
            case SHIPPED -> next == DELIVERED;
            case DELIVERED, CANCELLED -> false;
        };
    }
}
