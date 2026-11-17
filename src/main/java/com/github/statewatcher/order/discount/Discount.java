package com.github.statewatcher.order.discount;

import com.github.statewatcher.order.Order;

public interface Discount {
    public void apply(Order order);
}
