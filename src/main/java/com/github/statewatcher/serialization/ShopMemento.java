package com.github.statewatcher.serialization;

import com.github.statewatcher.serialization.dto.*;

import java.util.*;

public final class ShopMemento {
    private final List<ProductData> productsData;
    private final List<WarehouseStockData> warehouseStock;
    private final Map<String, Integer> warehouseCapacities;
    private final List<OrderData> ordersData;
    private final List<DiscountData> activeDiscounts;
    private final ShopSettingsData shopSettings;
    private final int version;
    private final String checksum;

    public ShopMemento(
            List<ProductData> productsData,
            List<WarehouseStockData> warehouseStock,
            Map<String, Integer> warehouseCapacities,
            List<OrderData> ordersData,
            List<DiscountData> activeDiscounts,
            ShopSettingsData shopSettings,
            int version,
            String checksum) {
        this.productsData = copyList(productsData, "productsData");
        this.warehouseStock = copyList(warehouseStock, "warehouseStock");
        this.warehouseCapacities = copyCapacities(warehouseCapacities);
        this.ordersData = copyList(ordersData, "ordersData");
        this.activeDiscounts = copyList(activeDiscounts, "activeDiscounts");
        this.shopSettings = Objects.requireNonNull(shopSettings, "shopSettings must not be null");
        if (version <= 0) {
            throw new IllegalArgumentException("Snapshot version must be positive: " + version);
        }
        this.version = version;
        Objects.requireNonNull(checksum, "checksum must not be null");
        if (checksum.isBlank()) {
            throw new IllegalArgumentException("checksum must not be blank");
        }
        this.checksum = checksum;
    }

    public List<ProductData> getProductsData() {
        return productsData;
    }

    public List<WarehouseStockData> getWarehouseStock() {
        return warehouseStock;
    }

    public Map<String, Integer> getWarehouseCapacities() {
        return warehouseCapacities;
    }

    public List<OrderData> getOrdersData() {
        return ordersData;
    }

    public List<DiscountData> getActiveDiscounts() {
        return activeDiscounts;
    }

    public ShopSettingsData getShopSettings() {
        return shopSettings;
    }

    public int getVersion() {
        return version;
    }

    public String getChecksum() {
        return checksum;
    }

    private static <T> List<T> copyList(List<T> source, String fieldName) {
        Objects.requireNonNull(source, fieldName + " must not be null");
        for (T element : source) {
            Objects.requireNonNull(element, fieldName + " must not contain null elements");
        }
        return List.copyOf(source);
    }

    private static Map<String, Integer> copyCapacities(Map<String, Integer> capacities) {
        Objects.requireNonNull(capacities, "warehouseCapacities must not be null");
        Map<String, Integer> copy = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : capacities.entrySet()) {
            String warehouseId = Objects.requireNonNull(entry.getKey(), "Warehouse id must not be null");
            if (warehouseId.isBlank()) {
                throw new IllegalArgumentException("Warehouse id must not be blank");
            }
            Integer capacity = Objects.requireNonNull(entry.getValue(), "Warehouse capacity must not be null");
            if (capacity <= 0) {
                throw new IllegalArgumentException("Warehouse capacity must be positive: " + capacity);
            }
            copy.put(warehouseId, capacity);
        }
        return Collections.unmodifiableMap(copy);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ShopMemento other)) {
            return false;
        }
        return version == other.version
                && productsData.equals(other.productsData)
                && warehouseStock.equals(other.warehouseStock)
                && warehouseCapacities.equals(other.warehouseCapacities)
                && ordersData.equals(other.ordersData)
                && activeDiscounts.equals(other.activeDiscounts)
                && shopSettings.equals(other.shopSettings)
                && checksum.equals(other.checksum);
    }

    @Override
    public int hashCode() {
        return Objects.hash(productsData, warehouseStock, warehouseCapacities, ordersData,
                activeDiscounts, shopSettings, version, checksum);
    }

    @Override
    public String toString() {
        return "ShopMemento{version=" + version
                + ", products=" + productsData.size()
                + ", stockEntries=" + warehouseStock.size()
                + ", orders=" + ordersData.size()
                + ", activeDiscounts=" + activeDiscounts.size()
                + ", checksum=" + checksum + "}";
    }
}
