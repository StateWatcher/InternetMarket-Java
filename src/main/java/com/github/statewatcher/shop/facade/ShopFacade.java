package com.github.statewatcher.shop.facade;

import com.github.statewatcher.factory.ProductFactory;
import com.github.statewatcher.factory.clothing.JacketFactory;
import com.github.statewatcher.factory.clothing.TShirtFactory;
import com.github.statewatcher.factory.electronics.LaptopFactory;
import com.github.statewatcher.factory.electronics.SmartphoneFactory;
import com.github.statewatcher.factory.food.BreadFactory;
import com.github.statewatcher.factory.food.MilkFactory;
import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.delivery.CourierDelivery;
import com.github.statewatcher.order.delivery.Delivery;
import com.github.statewatcher.order.delivery.DeliveryProxy;
import com.github.statewatcher.order.delivery.PickupDelivery;
import com.github.statewatcher.order.delivery.PostDelivery;
import com.github.statewatcher.order.discount.CashbackDiscount;
import com.github.statewatcher.order.discount.Discount;
import com.github.statewatcher.order.discount.FreeDeliveryDiscount;
import com.github.statewatcher.order.discount.GiftDiscount;
import com.github.statewatcher.order.discount.PercentDiscount;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.mediator.OrderMediator;
import com.github.statewatcher.warehouse.Warehouse;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ShopFacade {
    public static final String MAIN_WAREHOUSE = "main";
    public static final String SECONDARY_WAREHOUSE = "secondary";

    private final Map<String, Warehouse> warehouses = new LinkedHashMap<>();
    private final Map<String, ProductFactory> factories = new LinkedHashMap<>();
    private final Map<String, Delivery> deliveries = new LinkedHashMap<>();
    private final OrderManager orderManager;
    private final OrderMediator orderMediator;

    public ShopFacade() {
        this(new Warehouse(1000), new Warehouse(1000), new OrderManager());
    }

    public ShopFacade(Warehouse mainWarehouse, Warehouse secondaryWarehouse, OrderManager orderManager) {
        Objects.requireNonNull(mainWarehouse, "Main warehouse must not be null");
        Objects.requireNonNull(secondaryWarehouse, "Secondary warehouse must not be null");
        this.orderManager = Objects.requireNonNull(orderManager, "OrderManager must not be null");

        warehouses.put(MAIN_WAREHOUSE, mainWarehouse);
        warehouses.put(SECONDARY_WAREHOUSE, secondaryWarehouse);

        factories.put("smartphone", new SmartphoneFactory());
        factories.put("laptop", new LaptopFactory());
        factories.put("tshirt", new TShirtFactory());
        factories.put("jacket", new JacketFactory());
        factories.put("milk", new MilkFactory());
        factories.put("bread", new BreadFactory());

        deliveries.put("courier", new DeliveryProxy(new CourierDelivery()));
        deliveries.put("pickup", new DeliveryProxy(new PickupDelivery()));
        deliveries.put("post", new DeliveryProxy(new PostDelivery()));

        this.orderMediator = new OrderMediator(mainWarehouse, orderManager);
    }

    public String executeCommand(Command command) {
        Objects.requireNonNull(command, "Command must not be null");
        return command.execute();
    }

    public Product addProduct(String type, String name, BigDecimal price, double weight, int quantity) {
        ProductFactory factory = getFactory(type);
        Product product = factory.createProduct(name, price, weight);
        getMainWarehouse().addProduct(product, quantity);
        return product;
    }

    public Product changePrice(int productId, BigDecimal newPrice) {
        Product product = findProductInAnyWarehouse(productId);
        product.setPrice(newPrice);
        return product;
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

    public Order createOrder(String customer, Map<Integer, Integer> productQuantities, String deliveryType, List<String> discountNames) {
        Delivery delivery = getDelivery(deliveryType);
        List<Discount> discounts = new ArrayList<>();
        if (discountNames != null) {
            for (String discountName : discountNames) {
                discounts.add(createDiscount(discountName));
            }
        }
        return orderMediator.createOrder(customer, productQuantities, delivery, discounts);
    }

    public Order confirmPayment(int orderId) {
        return orderMediator.confirmPayment(orderId);
    }

    public Order shipOrder(int orderId) {
        return orderMediator.shipOrder(orderId);
    }

    public Order deliverOrder(int orderId) {
        return orderMediator.deliverOrder(orderId);
    }

    public Order cancelOrder(int orderId) {
        return orderMediator.cancelOrder(orderId);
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

    public List<Order> getOrders() {
        return orderManager.getOrders();
    }

    public OrderManager getOrderManager() {
        return orderManager;
    }

    public Delivery getDelivery(String name) {
        Objects.requireNonNull(name, "Delivery type must not be null");
        Delivery delivery = deliveries.get(name.toLowerCase(Locale.ROOT));
        if (delivery == null) {
            throw new IllegalArgumentException("Unknown delivery \"" + name + "\", available: " + deliveries.keySet());
        }
        return delivery;
    }

    public String formatProducts() {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Warehouse> entry : warehouses.entrySet()) {
            String name = entry.getKey();
            Warehouse warehouse = entry.getValue();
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
        return sb.toString().trim();
    }

    public String formatOrders() {
        List<Order> orders = orderManager.getOrders();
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
        return "Клиентов: " + orderManager.getCustomerCount() + "\n"
                + "Оборот: " + orderManager.getTurnover() + " руб.\n"
                + "Заказов: " + orders.size()
                + " (ожидают: " + pending + ", оплачены: " + paid + ", отправлены: " + shipped
                + ", доставлены: " + delivered + ", отменены: " + cancelled + ")\n"
                + "На складе main: " + getMainWarehouse().getTotalQuantity() + " шт., "
                + "secondary: " + getWarehouse(SECONDARY_WAREHOUSE).getTotalQuantity() + " шт.";
    }

    private ProductFactory getFactory(String type) {
        Objects.requireNonNull(type, "Product type must not be null");
        ProductFactory factory = factories.get(type.toLowerCase(Locale.ROOT));
        if (factory == null) {
            throw new IllegalArgumentException("Unknown product type \"" + type + "\", available: " + factories.keySet());
        }
        return factory;
    }

    private Product findProductInAnyWarehouse(int productId) {
        for (Warehouse warehouse : warehouses.values()) {
            var found = warehouse.findById(productId);
            if (found.isPresent()) {
                return found.get();
            }
        }
        throw new IllegalArgumentException("Product not found: #" + productId);
    }

    private Discount createDiscount(String name) {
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
