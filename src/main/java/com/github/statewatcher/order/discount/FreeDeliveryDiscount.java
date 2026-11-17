package com.github.statewatcher.order.discount;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;

public class FreeDeliveryDiscount implements Discount {
    @Override
    public void apply(Order order) {
        order.setDeliveryCost(BigDecimal.ZERO);
    }
}
