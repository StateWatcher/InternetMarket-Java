package com.github.statewatcher.serialization.dto;

import java.math.BigDecimal;
import java.util.Objects;

public record ProductData(
        int id,
        String type,
        String name,
        String category,
        BigDecimal price,
        double weight,
        BigDecimal basePrice,
        double baseWeight) {
    public ProductData {
        if (id < 0) {
            throw new IllegalArgumentException("Product id must be non-negative: " + id);
        }
        Objects.requireNonNull(type, "Product type must not be null");
        if (type.isBlank()) {
            throw new IllegalArgumentException("Product type must not be blank");
        }
        Objects.requireNonNull(name, "Product name must not be null");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        Objects.requireNonNull(category, "Category must not be null");
        if (category.isBlank()) {
            throw new IllegalArgumentException("Category must not be blank");
        }
        Objects.requireNonNull(price, "Price must not be null");
        if (price.signum() < 0) {
            throw new IllegalArgumentException("Price must be non-negative: " + price);
        }
        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException("Weight must be finite and non-negative: " + weight);
        }
        Objects.requireNonNull(basePrice, "Base price must not be null");
        if (basePrice.signum() < 0) {
            throw new IllegalArgumentException("Base price must be non-negative: " + basePrice);
        }
        if (!Double.isFinite(baseWeight) || baseWeight < 0) {
            throw new IllegalArgumentException("Base weight must be finite and non-negative: " + baseWeight);
        }
    }
}
