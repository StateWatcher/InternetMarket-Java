package com.github.statewatcher.serialization.dto;

import java.math.BigDecimal;
import java.util.Objects;

public record OrderItemData(
        int productId,
        int quantity,
        BigDecimal priceAtOrder) {
    public OrderItemData {
        if (productId < 0) {
            throw new IllegalArgumentException("Product id must be non-negative: " + productId);
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
        Objects.requireNonNull(priceAtOrder, "Price at order must not be null");
        if (priceAtOrder.signum() < 0) {
            throw new IllegalArgumentException("Price at order must be non-negative: " + priceAtOrder);
        }
    }
}
