package com.github.statewatcher.order.delivery;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;
import java.util.Objects;

public interface Delivery {
    BigDecimal getCost(Order order);

    String getEstimatedTime();

    boolean isAvailable(Order order);

    default void assignTo(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        order.setDelivery(this);
    }
}
