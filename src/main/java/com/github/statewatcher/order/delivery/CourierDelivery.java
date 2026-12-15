package com.github.statewatcher.order.delivery;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;
import java.util.Objects;

public class CourierDelivery implements Delivery {
    private static final BigDecimal COST = BigDecimal.valueOf(500);
    private static final String ESTIMATED_TIME = "1-2 дня";
    private static final double MAX_WEIGHT = 20.0;

    @Override
    public BigDecimal getCost(Order order) {
        return COST;
    }

    @Override
    public String getEstimatedTime() {
        return ESTIMATED_TIME;
    }

    @Override
    public boolean isAvailable(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        return order.getTotalWeight() <= MAX_WEIGHT;
    }

    @Override
    public void assignTo(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        order.setDelivery(this);
    }

    @Override
    public String getTypeKey() {
        return "courier";
    }
}
