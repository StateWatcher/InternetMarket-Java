package com.github.statewatcher.order.delivery;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;

public interface Delivery {
    BigDecimal getCost(Order order);

    String getEstimatedTime();

    boolean isAvailable(Order order);

    void assignTo(Order order);

    String getTypeKey();
}
