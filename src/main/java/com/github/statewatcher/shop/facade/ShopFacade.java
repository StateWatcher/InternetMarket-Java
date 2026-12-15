package com.github.statewatcher.shop.facade;

import com.github.statewatcher.logging.ErrorHandler;
import com.github.statewatcher.logging.LogEvent;
import com.github.statewatcher.logging.LogLevel;
import com.github.statewatcher.logging.LogSource;
import com.github.statewatcher.logging.proxy.LoggingProxy;
import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.delivery.Delivery;
import com.github.statewatcher.order.discount.*;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.serialization.ShopLoader;
import com.github.statewatcher.serialization.ShopMemento;
import com.github.statewatcher.serialization.ShopSaver;
import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.manager.PriceManager;
import com.github.statewatcher.shop.system.ActiveDiscount;
import com.github.statewatcher.shop.system.IShopStateObserver;
import com.github.statewatcher.shop.system.ShopSettings;
import com.github.statewatcher.shop.system.ShopSystem;
import com.github.statewatcher.warehouse.Warehouse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

public class ShopFacade implements AutoCloseable {
    public static final String MAIN_WAREHOUSE = ShopSystem.MAIN_WAREHOUSE;
    public static final String SECONDARY_WAREHOUSE = ShopSystem.SECONDARY_WAREHOUSE;

    private final ShopSystem shopSystem;
    private final ShopSaver shopSaver;
    private final ShopLoader shopLoader;
    private final LoggingProxy loggingProxy;
    private final PriceManager priceManager;
    private final ErrorHandler errorHandler;

    public ShopFacade() {
        this(new Warehouse(1000), new Warehouse(1000), new OrderManager(), new LoggingProxy());
    }

    public ShopFacade(Warehouse mainWarehouse, Warehouse secondaryWarehouse, OrderManager orderManager) {
        this(mainWarehouse, secondaryWarehouse, orderManager, new LoggingProxy());
    }

    public ShopFacade(
            Warehouse mainWarehouse,
            Warehouse secondaryWarehouse,
            OrderManager orderManager,
            LoggingProxy loggingProxy) {
        this.loggingProxy = Objects.requireNonNull(loggingProxy, "LoggingProxy must not be null");
        this.shopSystem = new ShopSystem(mainWarehouse, secondaryWarehouse, orderManager, this.loggingProxy);
        this.shopSaver = new ShopSaver();
        this.shopLoader = new ShopLoader();
        this.priceManager = new PriceManager(this.loggingProxy);
        this.errorHandler = new ErrorHandler(this.loggingProxy);
    }

    public String executeCommand(Command command) {
        Objects.requireNonNull(command, "Command must not be null");
        return command.execute();
    }

    public Product addProduct(String type, String name, BigDecimal price, double weight, int quantity) {
        Product product = shopSystem.getFactory(type).createProduct(name, price, weight);
        getMainWarehouse().addProduct(product, quantity);
        return product;
    }

    public Product changePrice(int productId, BigDecimal newPrice) {
        Product product = findProductInAnyWarehouse(productId);
        return priceManager.changePrice(product, newPrice);
    }

    public int changeQuantity(int productId, int delta) {
        Warehouse warehouse = getMainWarehouse();
        warehouse.changeQuantity(productId, delta);
        return warehouse.getQuantityOf(productId);
    }

    public void transferProduct(int productId, String fromName, String toName, Integer quantity) {
        Warehouse source = getWarehouse(fromName);
        Warehouse target = getWarehouse(toName);
        if (quantity == null) {
            source.transferProductTo(productId, target);
        } else {
            source.transferProductTo(productId, target, quantity);
        }
    }

    public void removeProduct(int productId) {
        boolean removed = getMainWarehouse().removeById(productId);
        if (!removed) {
            throw new IllegalArgumentException("Product not found in main warehouse: #" + productId);
        }
    }

    public Order createOrder(String customer,
                             Map<Integer, Integer> productQuantities,
                             String deliveryType,
                             List<String> discountNames) {
        Delivery delivery = getDelivery(deliveryType);
        List<Discount> discounts = new ArrayList<>();
        if (discountNames != null) {
            for (String discountName : discountNames) {
                discounts.add(createDiscount(discountName));
            }
        }
        for (ActiveDiscount active : shopSystem.getApplicableDiscounts()) {
            Discount candidate = active.toDiscount();
            if (!containsSameDiscountType(discounts, candidate)) {
                discounts.add(candidate);
            }
        }
        return shopSystem.getOrderMediator().createOrder(customer, productQuantities, delivery, discounts);
    }

    public Order confirmPayment(int orderId) {
        return shopSystem.getOrderMediator().confirmPayment(orderId);
    }

    public Order shipOrder(int orderId) {
        return shopSystem.getOrderMediator().shipOrder(orderId);
    }

    public Order deliverOrder(int orderId) {
        return shopSystem.getOrderMediator().deliverOrder(orderId);
    }

    public Order cancelOrder(int orderId) {
        return shopSystem.getOrderMediator().cancelOrder(orderId);
    }

    public void setLogger(String type, String filePath) {
        loggingProxy.setLoggerFromString(type, filePath);
    }

    public void setFormatter(String type) {
        loggingProxy.setFormatterFromString(type);
    }

    public LoggingProxy getLoggingProxy() {
        return loggingProxy;
    }

    public ErrorHandler getErrorHandler() {
        return errorHandler;
    }

    public ShopSystem getShopSystem() {
        return shopSystem;
    }

    public ShopMemento createMemento() {
        return shopSystem.createMemento();
    }

    public void restore(ShopMemento memento) {
        shopSystem.restore(memento);
    }

    public void saveShop(String filename) {
        shopSaver.save(shopSystem, filename);
        loggingProxy.log(new LogEvent(LogLevel.INFO, LogSource.SAVE, "Saved shop state to " + filename));
    }

    public void loadShop(String filename) {
        ShopMemento memento = shopLoader.load(filename);
        shopSystem.restore(memento);
        loggingProxy.log(new LogEvent(LogLevel.INFO, LogSource.LOAD, "Loaded shop state from " + filename));
    }

    public ActiveDiscount activateDiscount(String type, BigDecimal rate, Instant validUntil) {
        return shopSystem.activateDiscount(type, rate, validUntil);
    }

    public ActiveDiscount deactivateDiscount(String type) {
        return shopSystem.deactivateDiscount(type);
    }

    public List<ActiveDiscount> getActiveDiscounts() {
        return shopSystem.getActiveDiscounts();
    }

    public ShopSettings getSettings() {
        return shopSystem.getSettings();
    }

    public void updateSetting(String key, String value) {
        shopSystem.updateSetting(key, value);
    }

    public void subscribeStateObserver(IShopStateObserver observer) {
        shopSystem.subscribe(observer);
    }

    public void unsubscribeStateObserver(IShopStateObserver observer) {
        shopSystem.unsubscribe(observer);
    }

    @Override
    public void close() {
        loggingProxy.close();
    }

    public Warehouse getMainWarehouse() {
        return shopSystem.getMainWarehouse();
    }

    public Warehouse getWarehouse(String name) {
        return shopSystem.getWarehouse(name);
    }

    public List<Order> getOrders() {
        return shopSystem.getOrderManager().getOrders();
    }

    public OrderManager getOrderManager() {
        return shopSystem.getOrderManager();
    }

    public Delivery getDelivery(String name) {
        return shopSystem.getDelivery(name);
    }

    public String formatProducts() {
        StringBuilder sb = new StringBuilder();
        StringBuilder logSnapshot = new StringBuilder("Stock: ");
        boolean firstWarehouse = true;
        for (Map.Entry<String, Warehouse> entry : shopSystem.getWarehouses().entrySet()) {
            String name = entry.getKey();
            Warehouse warehouse = entry.getValue();
            if (!firstWarehouse) {
                logSnapshot.append(", ");
            }
            logSnapshot.append(name).append('=').append(warehouse);
            firstWarehouse = false;
            sb.append("Склад ").append(name)
                    .append(" (").append(warehouse.getTotalQuantity())
                    .append(" из ").append(warehouse.getMaxSize()).append(" шт.):\n");
            boolean empty = true;
            for (Product product : warehouse) {
                empty = false;
                int stock = warehouse.getQuantityOf(product.getId());
                int reserved = warehouse.getReservedQuantity(product.getId());
                int available = warehouse.getAvailableQuantity(product.getId());
                sb.append("  #").append(product.getId())
                        .append(' ').append(product.getName())
                        .append(" (").append(product.getCategory().getValue()).append("), ")
                        .append(product.getPrice()).append(" руб., ")
                        .append(product.getWeight()).append(" кг, остаток ")
                        .append(stock).append(" (резерв ").append(reserved)
                        .append(", доступно ").append(available).append(")\n");
            }
            if (empty) {
                sb.append("  пусто\n");
            }
        }
        loggingProxy.log(new LogEvent(LogLevel.INFO, LogSource.WAREHOUSE, logSnapshot.toString()));
        return sb.toString().trim();
    }

    public String formatOrders() {
        List<Order> orders = shopSystem.getOrderManager().getOrders();
        if (orders.isEmpty()) {
            return "Заказов пока нет.";
        }
        StringBuilder sb = new StringBuilder();
        for (Order order : orders) {
            sb.append(order).append("\n");
        }
        return sb.toString().trim();
    }

    public String formatStatistics() {
        OrderManager orderManager = shopSystem.getOrderManager();
        List<Order> orders = orderManager.getOrders();
        int pending = 0;
        int paid = 0;
        int shipped = 0;
        int delivered = 0;
        int cancelled = 0;
        for (Order order : orders) {
            switch (order.getStatus()) {
                case PENDING -> pending++;
                case PAID -> paid++;
                case SHIPPED -> shipped++;
                case DELIVERED -> delivered++;
                case CANCELLED -> cancelled++;
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Клиентов: ").append(orderManager.getCustomerCount()).append('\n')
                .append("Оборот: ").append(orderManager.getTurnover()).append(" руб.\n")
                .append("Заказов: ").append(orders.size())
                .append(" (ожидают: ").append(pending).append(", оплачены: ").append(paid)
                .append(", отправлены: ").append(shipped).append(", доставлены: ").append(delivered)
                .append(", отменены: ").append(cancelled).append(")\n")
                .append("На складе main: ").append(getMainWarehouse().getTotalQuantity()).append(" шт., ")
                .append("secondary: ").append(getWarehouse(SECONDARY_WAREHOUSE).getTotalQuantity()).append(" шт.\n")
                .append("Настройки: ").append(shopSystem.getSettings()).append('\n');

        List<ActiveDiscount> discounts = shopSystem.getActiveDiscounts();
        if (discounts.isEmpty()) {
            sb.append("Активные акции: нет");
        } else {
            sb.append("Активные акции: ");
            for (int i = 0; i < discounts.size(); i++) {
                if (i > 0) {
                    sb.append(", ");
                }
                sb.append(discounts.get(i));
            }
        }
        return sb.toString();
    }

    private Product findProductInAnyWarehouse(int productId) {
        for (Warehouse warehouse : shopSystem.getWarehouses().values()) {
            var found = warehouse.findById(productId);
            if (found.isPresent()) {
                return found.get();
            }
        }
        throw new IllegalArgumentException("Product not found: #" + productId);
    }

    private static boolean containsSameDiscountType(List<Discount> discounts, Discount candidate) {
        for (Discount existing : discounts) {
            if (existing.getClass().equals(candidate.getClass())) {
                return true;
            }
        }
        return false;
    }

    private static Discount createDiscount(String name) {
        Objects.requireNonNull(name, "Discount name must not be null");
        return switch (name.toLowerCase(Locale.ROOT).trim()) {
            case "percent" -> new PercentDiscount();
            case "cashback" -> new CashbackDiscount();
            case "free_delivery" -> new FreeDeliveryDiscount();
            case "gift" -> new GiftDiscount();
            default -> throw new IllegalArgumentException(
                    "Unknown discount \"" + name + "\", available: percent, cashback, free_delivery, gift");
        };
    }
}
