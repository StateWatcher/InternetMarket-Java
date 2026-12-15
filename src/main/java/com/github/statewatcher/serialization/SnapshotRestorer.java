package com.github.statewatcher.serialization;

import com.github.statewatcher.attribute.Price;
import com.github.statewatcher.factory.ProductFactory;
import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderItem;
import com.github.statewatcher.order.OrderStatus;
import com.github.statewatcher.order.delivery.Delivery;
import com.github.statewatcher.order.discount.*;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.serialization.dto.*;
import com.github.statewatcher.shop.mediator.OrderMediator;
import com.github.statewatcher.shop.system.ActiveDiscount;
import com.github.statewatcher.shop.system.ShopSettings;
import com.github.statewatcher.shop.system.ShopSystem;
import com.github.statewatcher.warehouse.Warehouse;

import java.time.Instant;
import java.util.*;
import java.util.function.Supplier;

public final class SnapshotRestorer {
    private record RestoredOrders(
            List<Order> orders,
            Map<Integer, Map<Integer, Integer>> reservations,
            Map<Integer, Integer> mainReservedSum) {
    }

    private SnapshotRestorer() {
    }

    public static RestoredShopState restore(
            ShopMemento memento,
            Map<String, ProductFactory> factories,
            Supplier<Map<String, Delivery>> deliveriesSupplier) {
        Objects.requireNonNull(memento, "ShopMemento must not be null");
        Objects.requireNonNull(factories, "Factories must not be null");
        Objects.requireNonNull(deliveriesSupplier, "Deliveries supplier must not be null");

        verifyMementoIntegrity(memento);

        ShopSettings newSettings = ShopSettings.fromData(memento.getShopSettings());
        Map<String, Warehouse> newWarehouses = restoreWarehouses(memento.getWarehouseCapacities(), newSettings);
        Map<Integer, Product> newCatalog = restoreCatalog(memento.getProductsData(), factories);
        Map<Integer, Integer> expectedMainReserved = restoreWarehouseStock(
                memento.getWarehouseStock(), newWarehouses, newCatalog);

        Map<String, Delivery> newDeliveries = deliveriesSupplier.get();
        requireDelivery(newDeliveries, newSettings.getDefaultDeliveryType());

        RestoredOrders restoredOrders = restoreOrders(memento.getOrdersData(), newCatalog, newDeliveries);
        if (!restoredOrders.mainReservedSum().equals(expectedMainReserved)) {
            throw new IllegalArgumentException("Warehouse reserved quantities " + expectedMainReserved
                    + " do not match order reservations " + restoredOrders.mainReservedSum());
        }

        OrderManager newOrderManager = new OrderManager(newSettings.getMaxActiveOrders());
        newOrderManager.restoreOrders(restoredOrders.orders());

        OrderMediator newOrderMediator = new OrderMediator(
                newWarehouses.get(ShopSystem.MAIN_WAREHOUSE), newOrderManager);
        newOrderMediator.restoreReservations(restoredOrders.reservations());

        Map<String, ActiveDiscount> newActiveDiscounts = restoreActiveDiscounts(memento.getActiveDiscounts());
        return new RestoredShopState(
                newWarehouses,
                newDeliveries,
                newOrderManager,
                newOrderMediator,
                newActiveDiscounts,
                newSettings);
    }

    private static void verifyMementoIntegrity(ShopMemento memento) {
        if (memento.getVersion() != FileValidator.CURRENT_VERSION) {
            throw new IllegalArgumentException("Unsupported snapshot version: " + memento.getVersion());
        }
        String canonicalBody = MementoSerializer.serializeBody(memento);
        String computedChecksum = FileValidator.computeChecksum(canonicalBody);
        if (!memento.getChecksum().equalsIgnoreCase(computedChecksum)) {
            throw new IllegalArgumentException("ShopMemento checksum validation failed");
        }
    }

    private static Map<String, Warehouse> restoreWarehouses(
            Map<String, Integer> capacities,
            ShopSettings settings) {
        if (!capacities.containsKey(ShopSystem.MAIN_WAREHOUSE)
                || !capacities.containsKey(ShopSystem.SECONDARY_WAREHOUSE)) {
            throw new IllegalArgumentException("Snapshot must contain both main and secondary warehouses");
        }
        if (capacities.get(ShopSystem.MAIN_WAREHOUSE) != settings.getWarehouseLoadLimit()) {
            throw new IllegalArgumentException("Main warehouse capacity ("
                    + capacities.get(ShopSystem.MAIN_WAREHOUSE)
                    + ") does not match settings warehouseLoadLimit ("
                    + settings.getWarehouseLoadLimit() + ")");
        }
        Map<String, Warehouse> result = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : capacities.entrySet()) {
            String warehouseId = entry.getKey();
            if (!ShopSystem.MAIN_WAREHOUSE.equals(warehouseId)
                    && !ShopSystem.SECONDARY_WAREHOUSE.equals(warehouseId)) {
                throw new IllegalArgumentException("Unsupported warehouse id in snapshot: " + warehouseId);
            }
            result.put(warehouseId, new Warehouse(entry.getValue()));
        }
        return result;
    }

    private static Map<Integer, Product> restoreCatalog(
            List<ProductData> productsData,
            Map<String, ProductFactory> factories) {
        Map<Integer, Product> catalog = new LinkedHashMap<>();
        for (ProductData pd : productsData) {
            if (catalog.containsKey(pd.id())) {
                throw new IllegalArgumentException("Duplicate product id in snapshot: " + pd.id());
            }
            ProductFactory factory = requireFactory(factories, pd.type());
            Product product = factory.createProductWithId(pd.id(), pd.name(), pd.price(), pd.weight());
            String expectedCategoryName = product.getCategory().name();
            String expectedCategoryValue = product.getCategory().getValue();
            if (!pd.category().equalsIgnoreCase(expectedCategoryName)
                    && !pd.category().equalsIgnoreCase(expectedCategoryValue)) {
                throw new IllegalArgumentException("Product #" + pd.id() + " category mismatch: expected "
                        + expectedCategoryName + ", got " + pd.category());
            }
            catalog.put(pd.id(), product);
        }
        return catalog;
    }

    private static Map<Integer, Integer> restoreWarehouseStock(
            List<WarehouseStockData> stockEntries,
            Map<String, Warehouse> warehouses,
            Map<Integer, Product> catalog) {
        Map<Integer, Integer> expectedMainReserved = new LinkedHashMap<>();
        for (WarehouseStockData stock : stockEntries) {
            Warehouse targetWarehouse = warehouses.get(stock.warehouseId());
            if (targetWarehouse == null) {
                throw new IllegalArgumentException("Unknown warehouse in stock entry: " + stock.warehouseId());
            }
            Product product = catalog.get(stock.productId());
            if (product == null) {
                throw new IllegalArgumentException("Unknown product id in stock entry: #" + stock.productId());
            }
            targetWarehouse.restoreStock(product, stock.quantity());
            if (stock.reservedQuantity() > 0) {
                if (!ShopSystem.MAIN_WAREHOUSE.equals(stock.warehouseId())) {
                    throw new IllegalArgumentException("Only main warehouse can hold reserved stock: "
                            + stock.warehouseId());
                }
                expectedMainReserved.put(stock.productId(), stock.reservedQuantity());
            }
        }
        return expectedMainReserved;
    }

    private static RestoredOrders restoreOrders(
            List<OrderData> ordersData,
            Map<Integer, Product> catalog,
            Map<String, Delivery> deliveries) {
        List<Order> orders = new ArrayList<>();
        Map<Integer, Map<Integer, Integer>> reservations = new LinkedHashMap<>();
        Map<Integer, Integer> mainReservedSum = new LinkedHashMap<>();

        for (OrderData od : ordersData) {
            Order restoredOrder = restoreOrder(od, catalog, deliveries);
            orders.add(restoredOrder);
            if (!od.reservedQuantities().isEmpty()) {
                reservations.put(od.id(), od.reservedQuantities());
                for (Map.Entry<Integer, Integer> resEntry : od.reservedQuantities().entrySet()) {
                    mainReservedSum.merge(resEntry.getKey(), resEntry.getValue(), Integer::sum);
                }
            }
        }
        return new RestoredOrders(orders, reservations, mainReservedSum);
    }

    private static Order restoreOrder(
            OrderData od,
            Map<Integer, Product> catalog,
            Map<String, Delivery> deliveries) {
        OrderStatus status = parseOrderStatus(od.status());

        List<OrderItem> restoredItems = new ArrayList<>();
        for (OrderItemData itemData : od.items()) {
            Product product = catalog.get(itemData.productId());
            if (product == null) {
                throw new IllegalArgumentException("Unknown product #" + itemData.productId()
                        + " referenced by order #" + od.id());
            }
            restoredItems.add(new OrderItem(product, itemData.quantity(), new Price(itemData.priceAtOrder())));
        }

        Delivery delivery = od.deliveryType() != null
                ? requireDelivery(deliveries, od.deliveryType())
                : null;

        List<Discount> restoredDiscounts = new ArrayList<>();
        for (DiscountData dd : od.appliedDiscounts()) {
            restoredDiscounts.add(restoreOrderDiscount(dd, catalog));
        }

        return Order.restore(
                od.id(),
                od.customer(),
                restoredItems,
                status,
                delivery,
                restoredDiscounts,
                od.itemsPrice(),
                od.deliveryCost(),
                od.bonusAmount(),
                Instant.parse(od.createdAt()));
    }

    private static Discount restoreOrderDiscount(DiscountData data, Map<Integer, Product> catalog) {
        String type = data.type().trim().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "percent" -> {
                if (data.percent() == null) {
                    throw new IllegalArgumentException("Order percent discount missing percent");
                }
                yield new PercentDiscount(data.percent());
            }
            case "cashback" -> {
                if (data.cashbackRate() == null) {
                    throw new IllegalArgumentException("Order cashback discount missing cashbackRate");
                }
                yield new CashbackDiscount(data.cashbackRate());
            }
            case "free_delivery" -> new FreeDeliveryDiscount();
            case "gift" -> {
                if (data.giftProductId() != null) {
                    Product giftProduct = catalog.get(data.giftProductId());
                    if (giftProduct == null) {
                        throw new IllegalArgumentException("Unknown gift product #" + data.giftProductId());
                    }
                    yield new GiftDiscount(giftProduct, data.giftQuantity());
                }
                yield new GiftDiscount();
            }
            default -> throw new IllegalArgumentException("Unknown order discount type: " + data.type());
        };
    }

    private static Map<String, ActiveDiscount> restoreActiveDiscounts(List<DiscountData> discountDataList) {
        Map<String, ActiveDiscount> result = new LinkedHashMap<>();
        for (DiscountData dd : discountDataList) {
            ActiveDiscount discount = ActiveDiscount.fromData(dd);
            result.put(discount.getType(), discount);
        }
        return result;
    }

    private static ProductFactory requireFactory(Map<String, ProductFactory> factories, String type) {
        ProductFactory factory = factories.get(type.toLowerCase(Locale.ROOT));
        if (factory == null) {
            throw new IllegalArgumentException("Unknown product type \"" + type + "\", available: " + factories.keySet());
        }
        return factory;
    }

    private static Delivery requireDelivery(Map<String, Delivery> deliveries, String name) {
        Delivery delivery = deliveries.get(name.toLowerCase(Locale.ROOT));
        if (delivery == null) {
            throw new IllegalArgumentException("Unknown delivery \"" + name + "\", available: " + deliveries.keySet());
        }
        return delivery;
    }

    private static OrderStatus parseOrderStatus(String rawStatus) {
        try {
            return OrderStatus.valueOf(rawStatus.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown order status: " + rawStatus, e);
        }
    }
}
