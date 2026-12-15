package com.github.statewatcher.serialization;

import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderItem;
import com.github.statewatcher.order.discount.*;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.ProductType;
import com.github.statewatcher.serialization.dto.*;
import com.github.statewatcher.shop.mediator.OrderMediator;
import com.github.statewatcher.shop.system.ActiveDiscount;
import com.github.statewatcher.shop.system.ShopSettings;
import com.github.statewatcher.shop.system.ShopSystem;
import com.github.statewatcher.warehouse.Warehouse;

import java.util.*;

public final class SnapshotBuilder {
    private SnapshotBuilder() {
    }

    public static ShopMemento build(
            Map<String, Warehouse> warehouses,
            OrderManager orderManager,
            OrderMediator orderMediator,
            Collection<ActiveDiscount> activeDiscounts,
            ShopSettings settings) {
        Objects.requireNonNull(warehouses, "Warehouses must not be null");
        Objects.requireNonNull(orderManager, "OrderManager must not be null");
        Objects.requireNonNull(orderMediator, "OrderMediator must not be null");
        Objects.requireNonNull(activeDiscounts, "Active discounts must not be null");
        Objects.requireNonNull(settings, "Settings must not be null");

        Warehouse mainWarehouse = warehouses.get(ShopSystem.MAIN_WAREHOUSE);
        ShopSettingsData settingsData = buildSettingsData(orderManager, mainWarehouse, settings);
        Map<String, Integer> warehouseCapacities = buildWarehouseCapacities(warehouses);
        List<Order> sortedOrders = collectSortedOrders(orderManager);
        Map<Integer, Product> uniqueProducts = collectUniqueProducts(warehouses, sortedOrders);

        List<ProductData> productsData = buildProductsData(uniqueProducts);
        List<WarehouseStockData> warehouseStock = buildWarehouseStock(warehouses);
        List<OrderData> ordersData = buildOrdersData(sortedOrders, orderMediator.getOrderReservationsSnapshot());
        List<DiscountData> activeDiscountsData = buildActiveDiscountsData(activeDiscounts);

        String jsonBody = MementoSerializer.serializeBody(
                productsData,
                warehouseStock,
                warehouseCapacities,
                ordersData,
                activeDiscountsData,
                settingsData);
        String checksum = FileValidator.computeChecksum(jsonBody);

        return new ShopMemento(
                productsData,
                warehouseStock,
                warehouseCapacities,
                ordersData,
                activeDiscountsData,
                settingsData,
                FileValidator.CURRENT_VERSION,
                checksum);
    }

    private static ShopSettingsData buildSettingsData(
            OrderManager orderManager,
            Warehouse mainWarehouse,
            ShopSettings settings) {
        return new ShopSettingsData(
                orderManager.getMaxActiveOrders(),
                mainWarehouse.getMaxSize(),
                settings.getDefaultDeliveryType(),
                settings.getRegion(),
                settings.getVatRate());
    }

    private static Map<String, Integer> buildWarehouseCapacities(Map<String, Warehouse> warehouses) {
        Map<String, Integer> capacities = new LinkedHashMap<>();
        for (Map.Entry<String, Warehouse> entry : warehouses.entrySet()) {
            capacities.put(entry.getKey(), entry.getValue().getMaxSize());
        }
        return capacities;
    }

    private static List<Order> collectSortedOrders(OrderManager orderManager) {
        List<Order> orders = new ArrayList<>(orderManager.getOrders());
        orders.sort(Comparator.comparingInt(Order::getId));
        return orders;
    }

    private static Map<Integer, Product> collectUniqueProducts(
            Map<String, Warehouse> warehouses,
            List<Order> orders) {
        Map<Integer, Product> uniqueProducts = new TreeMap<>();
        for (Warehouse warehouse : warehouses.values()) {
            for (Product product : warehouse) {
                uniqueProducts.putIfAbsent(product.getId(), product);
            }
        }
        for (Order order : orders) {
            for (OrderItem item : order.getItems()) {
                Product product = item.product();
                uniqueProducts.putIfAbsent(product.getId(), product);
            }
            for (Discount discount : order.getDiscounts()) {
                if (discount instanceof GiftDiscount gift) {
                    Product product = gift.getGiftItem().product();
                    uniqueProducts.putIfAbsent(product.getId(), product);
                }
            }
        }
        return uniqueProducts;
    }

    private static List<ProductData> buildProductsData(Map<Integer, Product> uniqueProducts) {
        List<ProductData> productsData = new ArrayList<>();
        for (Product product : uniqueProducts.values()) {
            productsData.add(toProductData(product));
        }
        return productsData;
    }

    private static List<WarehouseStockData> buildWarehouseStock(Map<String, Warehouse> warehouses) {
        List<WarehouseStockData> stock = new ArrayList<>();
        for (Map.Entry<String, Warehouse> entry : warehouses.entrySet()) {
            String warehouseId = entry.getKey();
            Warehouse warehouse = entry.getValue();
            for (Product product : warehouse) {
                stock.add(new WarehouseStockData(
                        warehouseId,
                        product.getId(),
                        warehouse.getQuantityOf(product.getId()),
                        warehouse.getReservedQuantity(product.getId())));
            }
        }
        return stock;
    }

    private static List<OrderData> buildOrdersData(
            List<Order> orders,
            Map<Integer, Map<Integer, Integer>> reservations) {
        List<OrderData> ordersData = new ArrayList<>();
        for (Order order : orders) {
            List<OrderItemData> itemDataList = new ArrayList<>();
            for (OrderItem item : order.getItems()) {
                itemDataList.add(new OrderItemData(
                        item.product().getId(),
                        item.quantity(),
                        item.unitPrice().getValue()));
            }
            List<DiscountData> discountDataList = new ArrayList<>();
            for (Discount discount : order.getDiscounts()) {
                discountDataList.add(toOrderDiscountData(discount));
            }
            String deliveryType = order.getDelivery() != null ? order.getDelivery().getTypeKey() : null;
            Map<Integer, Integer> reservedForOrder = reservations.getOrDefault(order.getId(), Map.of());
            ordersData.add(new OrderData(
                    order.getId(),
                    order.getCustomer(),
                    itemDataList,
                    order.getStatus().name(),
                    deliveryType,
                    discountDataList,
                    order.getItemsPrice(),
                    order.getDeliveryCost(),
                    order.getBonusAmount(),
                    order.getCreatedAt().toString(),
                    reservedForOrder));
        }
        return ordersData;
    }

    private static List<DiscountData> buildActiveDiscountsData(Collection<ActiveDiscount> activeDiscounts) {
        List<DiscountData> result = new ArrayList<>();
        for (ActiveDiscount discount : activeDiscounts) {
            result.add(discount.toData());
        }
        return result;
    }

    private static ProductData toProductData(Product product) {
        ProductType pt = product.getProductType();
        return new ProductData(
                product.getId(),
                product.getTypeKey(),
                product.getName(),
                product.getCategory().name(),
                product.getPrice(),
                product.getWeight(),
                pt.getBasePrice(),
                pt.getBaseWeight());
    }

    private static DiscountData toOrderDiscountData(Discount discount) {
        if (discount instanceof PercentDiscount percent) {
            return new DiscountData("percent", percent.getPercent(), null, true, null);
        }
        if (discount instanceof CashbackDiscount cashback) {
            return new DiscountData("cashback", null, cashback.getPercent(), true, null);
        }
        if (discount instanceof FreeDeliveryDiscount) {
            return new DiscountData("free_delivery", null, null, true, null);
        }
        if (discount instanceof GiftDiscount gift) {
            OrderItem giftItem = gift.getGiftItem();
            return new DiscountData("gift", null, null, true, null,
                    giftItem.product().getId(), giftItem.quantity());
        }
        throw new IllegalStateException("Unsupported discount class: " + discount.getClass().getName());
    }
}
