package com.github.statewatcher.order;

import com.github.statewatcher.attribute.Price;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.Objects;

public record OrderItem(Product product, int quantity, Price unitPrice) {
    public OrderItem {
        Objects.requireNonNull(product, "Product must not be null");
        Objects.requireNonNull(unitPrice, "Unit price must not be null");
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive: " + quantity);
        }
    }

    public OrderItem(Product product, int quantity) {
        this(product, quantity, new Price(Objects.requireNonNull(product, "Product must not be null").getPrice()));
    }

    public static OrderItem free(Product product, int quantity) {
        return new OrderItem(product, quantity, new Price(BigDecimal.ZERO));
    }

    public BigDecimal getTotalPrice() {
        return unitPrice.getValue().multiply(BigDecimal.valueOf(quantity));
    }

    public double getTotalWeight() {
        return product.getWeight() * quantity;
    }
}