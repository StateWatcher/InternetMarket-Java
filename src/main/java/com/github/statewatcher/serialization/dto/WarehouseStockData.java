package com.github.statewatcher.serialization.dto;

import java.util.Objects;

public record WarehouseStockData(
        String warehouseId,
        int productId,
        int quantity,
        int reservedQuantity) {
    public WarehouseStockData {
        Objects.requireNonNull(warehouseId, "Warehouse id must not be null");
        if (warehouseId.isBlank()) {
            throw new IllegalArgumentException("Warehouse id must not be blank");
        }
        if (productId < 0) {
            throw new IllegalArgumentException("Product id must be non-negative: " + productId);
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("Quantity must be non-negative: " + quantity);
        }
        if (reservedQuantity < 0) {
            throw new IllegalArgumentException("Reserved quantity must be non-negative: " + reservedQuantity);
        }
        if (reservedQuantity > quantity) {
            throw new IllegalArgumentException("Reserved quantity (" + reservedQuantity
                    + ") cannot exceed stock quantity (" + quantity + ")");
        }
    }
}
