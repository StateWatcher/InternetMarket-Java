package com.github.statewatcher.serialization.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public record OrderData(
        int id,
        String customer,
        List<OrderItemData> items,
        String status,
        String deliveryType,
        List<DiscountData> appliedDiscounts,
        BigDecimal itemsPrice,
        BigDecimal deliveryCost,
        BigDecimal bonusAmount,
        String createdAt,
        Map<Integer, Integer> reservedQuantities) {
    public OrderData {
        if (id < 0) {
            throw new IllegalArgumentException("Order id must be non-negative: " + id);
        }
        requireNonBlank(customer, "Customer");
        items = copyNonNullList(items, "Order items", "Order item");
        requireNonBlank(status, "Order status");
        if (deliveryType != null && deliveryType.isBlank()) {
            throw new IllegalArgumentException("Delivery type must not be blank when present");
        }
        appliedDiscounts = copyNonNullList(appliedDiscounts, "Applied discounts", "Applied discount");
        requireNonNegativeMoney(itemsPrice, "Items price");
        requireNonNegativeMoney(deliveryCost, "Delivery cost");
        requireNonNegativeMoney(bonusAmount, "Bonus amount");
        validateTimestamp(createdAt);
        reservedQuantities = copyReservedQuantities(reservedQuantities);
    }

    private static void requireNonBlank(String value, String label) {
        Objects.requireNonNull(value, label + " must not be null");
        if (value.isBlank()) {
            throw new IllegalArgumentException(label + " must not be blank");
        }
    }

    private static <T> List<T> copyNonNullList(List<T> source, String listLabel, String itemLabel) {
        Objects.requireNonNull(source, listLabel + " must not be null");
        for (T element : source) {
            Objects.requireNonNull(element, itemLabel + " must not be null");
        }
        return List.copyOf(source);
    }

    private static void validateTimestamp(String createdAt) {
        requireNonBlank(createdAt, "createdAt");
        try {
            Instant.parse(createdAt);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid createdAt timestamp: " + createdAt, e);
        }
    }

    private static Map<Integer, Integer> copyReservedQuantities(Map<Integer, Integer> source) {
        if (source == null) {
            return Map.of();
        }
        Map<Integer, Integer> copy = new LinkedHashMap<>();
        for (Map.Entry<Integer, Integer> entry : source.entrySet()) {
            Integer productId = Objects.requireNonNull(entry.getKey(), "Reserved product id must not be null");
            Integer qty = Objects.requireNonNull(entry.getValue(), "Reserved quantity must not be null");
            if (productId < 0) {
                throw new IllegalArgumentException("Reserved product id must be non-negative: " + productId);
            }
            if (qty <= 0) {
                throw new IllegalArgumentException("Reserved quantity must be positive: " + qty);
            }
            copy.put(productId, qty);
        }
        return Collections.unmodifiableMap(copy);
    }

    private static void requireNonNegativeMoney(BigDecimal value, String label) {
        Objects.requireNonNull(value, label + " must not be null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException(label + " must be non-negative: " + value);
        }
    }
}
