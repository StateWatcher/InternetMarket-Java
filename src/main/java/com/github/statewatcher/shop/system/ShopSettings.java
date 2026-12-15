package com.github.statewatcher.shop.system;

import com.github.statewatcher.serialization.dto.ShopSettingsData;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class ShopSettings {
    public static final int DEFAULT_MAX_ACTIVE_ORDERS = 5;
    public static final int DEFAULT_WAREHOUSE_LOAD_LIMIT = 1000;
    public static final String DEFAULT_DELIVERY_TYPE = "courier";
    public static final String DEFAULT_REGION = "RU";
    public static final BigDecimal DEFAULT_VAT_RATE = BigDecimal.valueOf(20);

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final Set<String> SUPPORTED_DELIVERIES = Set.of("courier", "pickup", "post");

    private int maxActiveOrders;
    private int warehouseLoadLimit;
    private String defaultDeliveryType;
    private String region;
    private BigDecimal vatRate;

    public ShopSettings() {
        this(DEFAULT_MAX_ACTIVE_ORDERS, DEFAULT_WAREHOUSE_LOAD_LIMIT, DEFAULT_DELIVERY_TYPE,
                DEFAULT_REGION, DEFAULT_VAT_RATE);
    }

    public ShopSettings(int maxActiveOrders, int warehouseLoadLimit) {
        this(maxActiveOrders, warehouseLoadLimit, DEFAULT_DELIVERY_TYPE, DEFAULT_REGION, DEFAULT_VAT_RATE);
    }

    public ShopSettings(
            int maxActiveOrders,
            int warehouseLoadLimit,
            String defaultDeliveryType,
            String region,
            BigDecimal vatRate) {
        setMaxActiveOrders(maxActiveOrders);
        setWarehouseLoadLimit(warehouseLoadLimit);
        setDefaultDeliveryType(defaultDeliveryType);
        setRegion(region);
        setVatRate(vatRate);
    }

    public ShopSettings(ShopSettings other) {
        Objects.requireNonNull(other, "ShopSettings must not be null");
        this.maxActiveOrders = other.maxActiveOrders;
        this.warehouseLoadLimit = other.warehouseLoadLimit;
        this.defaultDeliveryType = other.defaultDeliveryType;
        this.region = other.region;
        this.vatRate = other.vatRate;
    }

    public int getMaxActiveOrders() {
        return maxActiveOrders;
    }

    public void setMaxActiveOrders(int maxActiveOrders) {
        if (maxActiveOrders <= 0) {
            throw new IllegalArgumentException("maxActiveOrders must be positive: " + maxActiveOrders);
        }
        this.maxActiveOrders = maxActiveOrders;
    }

    public int getWarehouseLoadLimit() {
        return warehouseLoadLimit;
    }

    public void setWarehouseLoadLimit(int warehouseLoadLimit) {
        if (warehouseLoadLimit <= 0) {
            throw new IllegalArgumentException("warehouseLoadLimit must be positive: " + warehouseLoadLimit);
        }
        this.warehouseLoadLimit = warehouseLoadLimit;
    }

    public String getDefaultDeliveryType() {
        return defaultDeliveryType;
    }

    public void setDefaultDeliveryType(String defaultDeliveryType) {
        Objects.requireNonNull(defaultDeliveryType, "defaultDeliveryType must not be null");
        String normalized = defaultDeliveryType.trim().toLowerCase(Locale.ROOT);
        if (!SUPPORTED_DELIVERIES.contains(normalized)) {
            throw new IllegalArgumentException("Unknown default delivery \"" + defaultDeliveryType
                    + "\", available: " + SUPPORTED_DELIVERIES);
        }
        this.defaultDeliveryType = normalized;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        Objects.requireNonNull(region, "region must not be null");
        String trimmed = region.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("region must not be blank");
        }
        this.region = trimmed;
    }

    public BigDecimal getVatRate() {
        return vatRate;
    }

    public void setVatRate(BigDecimal vatRate) {
        Objects.requireNonNull(vatRate, "vatRate must not be null");
        if (vatRate.signum() < 0 || vatRate.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("vatRate must be between 0 and 100: " + vatRate);
        }
        this.vatRate = vatRate;
    }

    public static ShopSettings fromData(ShopSettingsData data) {
        Objects.requireNonNull(data, "ShopSettingsData must not be null");
        return new ShopSettings(
                data.maxActiveOrders(),
                data.warehouseLoadLimit(),
                data.defaultDeliveryType(),
                data.region(),
                data.vatRate());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ShopSettings other)) {
            return false;
        }
        return maxActiveOrders == other.maxActiveOrders
                && warehouseLoadLimit == other.warehouseLoadLimit
                && defaultDeliveryType.equals(other.defaultDeliveryType)
                && region.equals(other.region)
                && vatRate.compareTo(other.vatRate) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(maxActiveOrders, warehouseLoadLimit, defaultDeliveryType, region,
                vatRate.stripTrailingZeros());
    }

    @Override
    public String toString() {
        return "maxActiveOrders=" + maxActiveOrders
                + ", warehouseLoadLimit=" + warehouseLoadLimit
                + ", defaultDelivery=" + defaultDeliveryType
                + ", region=" + region
                + ", vatRate=" + vatRate + "%";
    }
}
