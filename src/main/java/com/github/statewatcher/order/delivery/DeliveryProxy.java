package com.github.statewatcher.order.delivery;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class DeliveryProxy implements Delivery {
    private static final String LOG_PREFIX = "[DELIVERY] ";

    private final Delivery realDelivery;
    private final Map<Integer, BigDecimal> costCache = new HashMap<>();

    public DeliveryProxy(Delivery realDelivery) {
        this.realDelivery = Objects.requireNonNull(realDelivery, "Real delivery must not be null");
    }

    @Override
    public BigDecimal getCost(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        log("getCost для заказа #" + order.getId());
        if (!isAvailable(order)) {
            throw new IllegalStateException(realDelivery.getClass().getSimpleName() + " is not available for order " + order.getId());
        }
        BigDecimal cached = costCache.get(order.getId());
        if (cached != null) {
            log("стоимость из кеша: " + cached);
            return cached;
        }
        BigDecimal cost = realDelivery.getCost(order);
        costCache.put(order.getId(), cost);
        log("стоимость рассчитана и сохранена в кеш: " + cost);
        return cost;
    }

    @Override
    public String getEstimatedTime() {
        log("getEstimatedTime");
        return realDelivery.getEstimatedTime();
    }

    @Override
    public boolean isAvailable(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        if (order.getItems().isEmpty()) {
            log("заказ #" + order.getId() + " пуст, доставка недоступна");
            return false;
        }
        boolean available = realDelivery.isAvailable(order);
        log("isAvailable для заказа #" + order.getId() + " (" + order.getTotalWeight() + " кг): " + available);
        return available;
    }

    private void log(String message) {
        System.out.println(LOG_PREFIX + realDelivery.getClass().getSimpleName() + ": " + message);
    }
}
