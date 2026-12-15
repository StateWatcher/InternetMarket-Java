package com.github.statewatcher.serialization.dto;

import java.math.BigDecimal;
import java.util.Objects;

public record ShopSettingsData(
        int maxActiveOrders,
        int warehouseLoadLimit,
        String defaultDeliveryType,
        String region,
        BigDecimal vatRate) {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public ShopSettingsData {
        if (maxActiveOrders <= 0) {
            throw new IllegalArgumentException("maxActiveOrders must be positive: " + maxActiveOrders);
        }
        if (warehouseLoadLimit <= 0) {
            throw new IllegalArgumentException("warehouseLoadLimit must be positive: " + warehouseLoadLimit);
        }
        Objects.requireNonNull(defaultDeliveryType, "defaultDeliveryType must not be null");
        if (defaultDeliveryType.isBlank()) {
            throw new IllegalArgumentException("defaultDeliveryType must not be blank");
        }
        Objects.requireNonNull(region, "region must not be null");
        if (region.isBlank()) {
            throw new IllegalArgumentException("region must not be blank");
        }
        Objects.requireNonNull(vatRate, "vatRate must not be null");
        if (vatRate.signum() < 0 || vatRate.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("vatRate must be between 0 and 100: " + vatRate);
        }
    }
}
