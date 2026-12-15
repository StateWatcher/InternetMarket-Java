package com.github.statewatcher.shop.system;

import com.github.statewatcher.factory.ProductFactory;
import com.github.statewatcher.factory.clothing.JacketFactory;
import com.github.statewatcher.factory.clothing.TShirtFactory;
import com.github.statewatcher.factory.electronics.LaptopFactory;
import com.github.statewatcher.factory.electronics.SmartphoneFactory;
import com.github.statewatcher.factory.food.BreadFactory;
import com.github.statewatcher.factory.food.MilkFactory;
import com.github.statewatcher.logging.ILogger;
import com.github.statewatcher.order.delivery.*;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.serialization.RestoredShopState;
import com.github.statewatcher.serialization.ShopMemento;
import com.github.statewatcher.serialization.SnapshotBuilder;
import com.github.statewatcher.serialization.SnapshotRestorer;
import com.github.statewatcher.shop.mediator.OrderMediator;
import com.github.statewatcher.warehouse.Warehouse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import java.util.function.Predicate;

public class ShopSystem {
    public static final String MAIN_WAREHOUSE = "main";
    public static final String SECONDARY_WAREHOUSE = "secondary";

    private Map<String, Warehouse> warehouses = new LinkedHashMap<>();
    private final Map<String, ProductFactory> factories;
    private Map<String, Delivery> deliveries;
    private OrderManager orderManager;
    private OrderMediator orderMediator;
    private Map<String, ActiveDiscount> activeDiscounts = new LinkedHashMap<>();
    private ShopSettings settings;
    private final List<IShopStateObserver> observers = new ArrayList<>();
    private final ILogger logger;

    public ShopSystem(
            Warehouse mainWarehouse,
            Warehouse secondaryWarehouse,
            OrderManager orderManager,
            ILogger logger) {
        Objects.requireNonNull(mainWarehouse, "Main warehouse must not be null");
        Objects.requireNonNull(secondaryWarehouse, "Secondary warehouse must not be null");
        this.orderManager = Objects.requireNonNull(orderManager, "OrderManager must not be null");
        this.logger = Objects.requireNonNull(logger, "Logger must not be null");

        this.settings = new ShopSettings(orderManager.getMaxActiveOrders(), mainWarehouse.getMaxSize());
        mainWarehouse.setLogger(this.logger);
        secondaryWarehouse.setLogger(this.logger);
        this.orderManager.setLogger(this.logger);

        this.warehouses.put(MAIN_WAREHOUSE, mainWarehouse);
        this.warehouses.put(SECONDARY_WAREHOUSE, secondaryWarehouse);
        this.factories = createDefaultFactories();
        this.deliveries = createDefaultDeliveries();
        this.orderMediator = new OrderMediator(mainWarehouse, this.orderManager);
    }

    public Warehouse getMainWarehouse() {
        return warehouses.get(MAIN_WAREHOUSE);
    }

    public Warehouse getWarehouse(String name) {
        Objects.requireNonNull(name, "Warehouse name must not be null");
        Warehouse warehouse = warehouses.get(name.toLowerCase(Locale.ROOT));
        if (warehouse == null) {
            throw new IllegalArgumentException("Unknown warehouse \"" + name + "\", available: " + warehouses.keySet());
        }
        return warehouse;
    }

    public Map<String, Warehouse> getWarehouses() {
        return Collections.unmodifiableMap(warehouses);
    }

    public ProductFactory getFactory(String type) {
        Objects.requireNonNull(type, "Product type must not be null");
        ProductFactory factory = factories.get(type.toLowerCase(Locale.ROOT));
        if (factory == null) {
            throw new IllegalArgumentException("Unknown product type \"" + type + "\", available: " + factories.keySet());
        }
        return factory;
    }

    public Delivery getDelivery(String name) {
        Objects.requireNonNull(name, "Delivery type must not be null");
        Delivery delivery = deliveries.get(name.toLowerCase(Locale.ROOT));
        if (delivery == null) {
            throw new IllegalArgumentException("Unknown delivery \"" + name + "\", available: " + deliveries.keySet());
        }
        return delivery;
    }

    public OrderManager getOrderManager() {
        return orderManager;
    }

    public OrderMediator getOrderMediator() {
        return orderMediator;
    }

    public ShopSettings getSettings() {
        return new ShopSettings(settings);
    }

    public void updateSetting(String key, String value) {
        Objects.requireNonNull(key, "Setting key must not be null");
        Objects.requireNonNull(value, "Setting value must not be null");
        switch (key.trim().toLowerCase(Locale.ROOT)) {
            case "max_active_orders", "maxactiveorders" -> {
                int maxActive = parsePositiveInt(value, "max_active_orders");
                orderManager.setMaxActiveOrders(maxActive);
                settings.setMaxActiveOrders(maxActive);
            }
            case "warehouse_load_limit", "warehouseloadlimit" -> {
                int limit = parsePositiveInt(value, "warehouse_load_limit");
                getMainWarehouse().setMaxSize(limit);
                settings.setWarehouseLoadLimit(limit);
            }
            case "default_delivery", "defaultdeliverytype", "default_delivery_type" -> {
                getDelivery(value);
                settings.setDefaultDeliveryType(value);
            }
            case "region" -> settings.setRegion(value);
            case "vat_rate", "vatrate" -> settings.setVatRate(parseVatRate(value));
            default -> throw new IllegalArgumentException(
                    "Unknown setting \"" + key + "\", available: max_active_orders, warehouse_load_limit, "
                            + "default_delivery, region, vat_rate");
        }
    }

    public ActiveDiscount activateDiscount(String type, BigDecimal rate, Instant validUntil) {
        ActiveDiscount created = ActiveDiscount.create(type, rate, validUntil);
        activeDiscounts.put(created.getType(), created);
        return created.copy();
    }

    public ActiveDiscount deactivateDiscount(String type) {
        Objects.requireNonNull(type, "Discount type must not be null");
        String normalized = type.trim().toLowerCase(Locale.ROOT);
        ActiveDiscount discount = activeDiscounts.get(normalized);
        if (discount == null) {
            throw new IllegalArgumentException("Discount is not registered: " + normalized);
        }
        if (!discount.isActive()) {
            throw new IllegalStateException("Discount \"" + normalized + "\" is already inactive");
        }
        discount.deactivate();
        return discount.copy();
    }

    public List<ActiveDiscount> getActiveDiscounts() {
        return filterDiscounts(ActiveDiscount::isActive);
    }

    public List<ActiveDiscount> getApplicableDiscounts() {
        return filterDiscounts(ActiveDiscount::isApplicableNow);
    }

    public void subscribe(IShopStateObserver observer) {
        Objects.requireNonNull(observer, "Observer must not be null");
        if (!observers.contains(observer)) {
            observers.add(observer);
        }
    }

    public void unsubscribe(IShopStateObserver observer) {
        observers.remove(observer);
    }

    public void notifyObservers() {
        RuntimeException firstError = null;
        for (IShopStateObserver observer : new ArrayList<>(observers)) {
            try {
                observer.onStateRestored(this);
            } catch (RuntimeException e) {
                if (firstError == null) {
                    firstError = e;
                } else if (firstError != e) {
                    firstError.addSuppressed(e);
                }
            }
        }
        if (firstError != null) {
            throw firstError;
        }
    }

    public ShopMemento createMemento() {
        return SnapshotBuilder.build(
                warehouses,
                orderManager,
                orderMediator,
                activeDiscounts.values(),
                settings);
    }

    public void restore(ShopMemento memento) {
        RestoredShopState restored = SnapshotRestorer.restore(
                memento,
                factories,
                ShopSystem::createDefaultDeliveries);

        for (Warehouse warehouse : restored.warehouses().values()) {
            warehouse.setLogger(logger);
        }
        restored.orderManager().setLogger(logger);

        this.warehouses = restored.warehouses();
        this.deliveries = restored.deliveries();
        this.orderManager = restored.orderManager();
        this.orderMediator = restored.orderMediator();
        this.activeDiscounts = restored.activeDiscounts();
        this.settings = restored.settings();

        notifyObservers();
    }

    private List<ActiveDiscount> filterDiscounts(Predicate<ActiveDiscount> predicate) {
        List<ActiveDiscount> result = new ArrayList<>();
        for (ActiveDiscount discount : activeDiscounts.values()) {
            if (predicate.test(discount)) {
                result.add(discount.copy());
            }
        }
        return Collections.unmodifiableList(result);
    }

    private static Map<String, ProductFactory> createDefaultFactories() {
        Map<String, ProductFactory> map = new LinkedHashMap<>();
        map.put("smartphone", new SmartphoneFactory());
        map.put("laptop", new LaptopFactory());
        map.put("tshirt", new TShirtFactory());
        map.put("jacket", new JacketFactory());
        map.put("milk", new MilkFactory());
        map.put("bread", new BreadFactory());
        return Collections.unmodifiableMap(map);
    }

    private static Map<String, Delivery> createDefaultDeliveries() {
        Map<String, Delivery> map = new LinkedHashMap<>();
        map.put("courier", new DeliveryProxy(new CourierDelivery()));
        map.put("pickup", new DeliveryProxy(new PickupDelivery()));
        map.put("post", new DeliveryProxy(new PostDelivery()));
        return map;
    }

    private static int parsePositiveInt(String raw, String name) {
        try {
            int value = Integer.parseInt(raw.trim());
            if (value <= 0) {
                throw new IllegalArgumentException(name + " must be positive: " + value);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Expected integer for " + name + ", got: " + raw, e);
        }
    }

    private static BigDecimal parseVatRate(String raw) {
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Expected decimal number for vat_rate, got: " + raw, e);
        }
    }
}
