package com.github.statewatcher.order.delivery;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class DeliveryProxy implements Delivery {
    private static final String LOG_PREFIX = "[DELIVERY] ";

    private record CacheKey(int orderId, double weight) {
    }

    private final Delivery realDelivery;
    private final Map<CacheKey, BigDecimal> costCache = new HashMap<>();
    private final List<String> logs = new ArrayList<>();

    public DeliveryProxy(Delivery realDelivery) {
        this.realDelivery = Objects.requireNonNull(realDelivery, "Real delivery must not be null");
    }

    @Override
    public BigDecimal getCost(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        if (!checkAvailable(order)) {
            log("отказ для заказа #" + order.getId() + " (" + order.getTotalWeight() + " кг)");
            throw new IllegalStateException(realDelivery.getClass().getSimpleName() + " is not available for order " + order.getId());
        }
        CacheKey key = new CacheKey(order.getId(), order.getTotalWeight());
        BigDecimal cached = costCache.get(key);
        if (cached != null) {
            log("попадание в кеш для заказа #" + order.getId() + ": " + cached);
            return cached;
        }
        BigDecimal cost = realDelivery.getCost(order);
        costCache.put(key, cost);
        log("расчёт стоимости для заказа #" + order.getId() + ": " + cost);
        return cost;
    }

    @Override
    public String getEstimatedTime() {
        return realDelivery.getEstimatedTime();
    }

    @Override
    public boolean isAvailable(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        boolean available = checkAvailable(order);
        log("проверка доступности для заказа #" + order.getId() + " (" + order.getTotalWeight() + " кг): " + available);
        return available;
    }

    @Override
    public void assignTo(Order order) {
        Objects.requireNonNull(order, "Order must not be null");
        order.setDelivery(this);
    }

    public List<String> getLogs() {
        return Collections.unmodifiableList(logs);
    }

    private boolean checkAvailable(Order order) {
        return !order.getItems().isEmpty() && realDelivery.isAvailable(order);
    }

    private void log(String message) {
        String entry = LOG_PREFIX + realDelivery.getClass().getSimpleName() + ": " + message;
        logs.add(entry);
        System.out.println(entry);
    }
}
