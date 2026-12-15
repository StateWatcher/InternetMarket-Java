package com.github.statewatcher.order.delivery;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;
import java.util.Objects;

public class PickupDelivery implements Delivery {
    private static final String ESTIMATED_TIME = "1-3 дня";

    @Override
    public BigDecimal getCost(Order order) {
        return BigDecimal.ZERO;
    }

    @Override
    public String getEstimatedTime() {
        return ESTIMATED_TIME;
    }

    @Override
    public boolean isAvailable(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        return true;
    }

    @Override
    public void assignTo(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        order.setDelivery(this);
    }

    @Override
    public String getTypeKey() {
        return "pickup";
    }
}
