package com.github.statewatcher.order.io;

import com.github.statewatcher.factory.ProductFactory;
import com.github.statewatcher.factory.clothing.JacketFactory;
import com.github.statewatcher.factory.clothing.TShirtFactory;
import com.github.statewatcher.factory.electronics.LaptopFactory;
import com.github.statewatcher.factory.electronics.SmartphoneFactory;
import com.github.statewatcher.factory.food.BreadFactory;
import com.github.statewatcher.factory.food.MilkFactory;
import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderItem;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class OrderParser {
    private static final String ITEM_SEPARATOR = ";";
    private static final String FIELD_SEPARATOR = ",";
    private static final int ITEM_FIELDS = 5;

    private static final Map<String, ProductFactory> factories = new HashMap<>();

    static {
        factories.put("smartphone", new SmartphoneFactory());
        factories.put("laptop", new LaptopFactory());
        factories.put("tshirt", new TShirtFactory());
        factories.put("jacket", new JacketFactory());
        factories.put("milk", new MilkFactory());
        factories.put("bread", new BreadFactory());
    }

    private OrderParser() {
    }

    public static Order parse(String line) {
        Objects.requireNonNull(line, "Line must not be null");
        String[] parts = line.split(ITEM_SEPARATOR, -1);
        String customer = parts[0].trim();
        if (customer.isEmpty()) {
            throw new IllegalArgumentException("Customer must not be empty: \"" + line + "\"");
        }
        List<OrderItem> items = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            items.add(parseItem(parts[i]));
        }
        return new Order(customer, items);
    }

    private static OrderItem parseItem(String item) {
        String[] fields = item.split(FIELD_SEPARATOR, -1);
        if (fields.length != ITEM_FIELDS) {
            throw new IllegalArgumentException(
                    "Item must have " + ITEM_FIELDS + " fields (type,name,price,quantity,weight): \"" + item + "\"");
        }
        String type = fields[0].trim();
        ProductFactory factory = factories.get(type);
        if (factory == null) {
            throw new IllegalArgumentException("Unknown product type \"" + type + "\", expected one of " + factories.keySet());
        }
        String name = fields[1].trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Product name must not be empty: \"" + item + "\"");
        }
        try {
            BigDecimal price = new BigDecimal(fields[2].trim());
            int quantity = Integer.parseInt(fields[3].trim());
            double weight = Double.parseDouble(fields[4].trim());
            Product product = factory.createProduct(name, price, weight);
            return new OrderItem(product, quantity);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid number in item: \"" + item + "\"", e);
        }
    }
}
