package com.github.statewatcher.serialization;

import com.github.statewatcher.serialization.dto.*;
import com.google.gson.*;

import java.math.BigDecimal;
import java.util.*;

public final class MementoSerializer {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private MementoSerializer() {
    }

    public static String serializeBody(ShopMemento memento) {
        Objects.requireNonNull(memento, "Memento must not be null");
        return serializeBody(
                memento.getProductsData(),
                memento.getWarehouseStock(),
                memento.getWarehouseCapacities(),
                memento.getOrdersData(),
                memento.getActiveDiscounts(),
                memento.getShopSettings());
    }

    public static String serializeBody(
            List<ProductData> productsData,
            List<WarehouseStockData> warehouseStock,
            Map<String, Integer> warehouseCapacities,
            List<OrderData> ordersData,
            List<DiscountData> activeDiscounts,
            ShopSettingsData shopSettings) {
        Objects.requireNonNull(productsData, "productsData must not be null");
        Objects.requireNonNull(warehouseStock, "warehouseStock must not be null");
        Objects.requireNonNull(warehouseCapacities, "warehouseCapacities must not be null");
        Objects.requireNonNull(ordersData, "ordersData must not be null");
        Objects.requireNonNull(activeDiscounts, "activeDiscounts must not be null");
        Objects.requireNonNull(shopSettings, "shopSettings must not be null");

        JsonObject root = new JsonObject();
        root.add("shopSettings", serializeShopSettings(shopSettings));

        JsonObject capacitiesObj = new JsonObject();
        for (Map.Entry<String, Integer> entry : warehouseCapacities.entrySet()) {
            capacitiesObj.addProperty(entry.getKey(), entry.getValue());
        }
        root.add("warehouseCapacities", capacitiesObj);

        JsonArray productsArray = new JsonArray();
        for (ProductData product : productsData) {
            productsArray.add(serializeProduct(product));
        }
        root.add("productsData", productsArray);

        JsonArray stockArray = new JsonArray();
        for (WarehouseStockData stock : warehouseStock) {
            stockArray.add(serializeWarehouseStock(stock));
        }
        root.add("warehouseStock", stockArray);

        JsonArray activeDiscountsArray = new JsonArray();
        for (DiscountData discount : activeDiscounts) {
            activeDiscountsArray.add(serializeDiscount(discount));
        }
        root.add("activeDiscounts", activeDiscountsArray);

        JsonArray ordersArray = new JsonArray();
        for (OrderData order : ordersData) {
            ordersArray.add(serializeOrder(order));
        }
        root.add("ordersData", ordersArray);

        return GSON.toJson(root);
    }

    public static ShopMemento deserializeMemento(String jsonBody, int version, String checksum) {
        Objects.requireNonNull(jsonBody, "JSON body must not be null");
        if (jsonBody.isBlank()) {
            throw new IllegalArgumentException("Save file JSON body must not be empty");
        }
        JsonElement parsed;
        try {
            parsed = JsonParser.parseString(jsonBody);
        } catch (JsonSyntaxException e) {
            throw new IllegalArgumentException("Malformed JSON in save file", e);
        }
        if (!parsed.isJsonObject()) {
            throw new IllegalArgumentException("Save file root must be a JSON object");
        }
        JsonObject root = parsed.getAsJsonObject();

        ShopSettingsData settings = deserializeShopSettings(requireObject(root, "shopSettings"));

        JsonObject capacitiesObj = requireObject(root, "warehouseCapacities");
        Map<String, Integer> warehouseCapacities = new LinkedHashMap<>();
        for (String warehouseId : capacitiesObj.keySet()) {
            warehouseCapacities.put(warehouseId, requireInt(capacitiesObj, warehouseId));
        }

        List<ProductData> productsData = new ArrayList<>();
        for (JsonElement element : requireArray(root, "productsData")) {
            productsData.add(deserializeProduct(asObject(element, "productsData item")));
        }

        List<WarehouseStockData> warehouseStock = new ArrayList<>();
        for (JsonElement element : requireArray(root, "warehouseStock")) {
            warehouseStock.add(deserializeWarehouseStock(asObject(element, "warehouseStock item")));
        }

        List<DiscountData> activeDiscounts = new ArrayList<>();
        for (JsonElement element : requireArray(root, "activeDiscounts")) {
            activeDiscounts.add(deserializeDiscount(asObject(element, "activeDiscounts item")));
        }

        List<OrderData> ordersData = new ArrayList<>();
        for (JsonElement element : requireArray(root, "ordersData")) {
            ordersData.add(deserializeOrder(asObject(element, "ordersData item")));
        }

        return new ShopMemento(
                productsData,
                warehouseStock,
                warehouseCapacities,
                ordersData,
                activeDiscounts,
                settings,
                version,
                checksum);
    }

    public static JsonObject serializeProduct(ProductData product) {
        Objects.requireNonNull(product, "ProductData must not be null");
        JsonObject obj = new JsonObject();
        obj.addProperty("id", product.id());
        obj.addProperty("type", product.type());
        obj.addProperty("name", product.name());
        obj.addProperty("category", product.category());
        obj.addProperty("price", product.price().toPlainString());
        obj.addProperty("weight", normalizeZero(product.weight()));
        obj.addProperty("basePrice", product.basePrice().toPlainString());
        obj.addProperty("baseWeight", normalizeZero(product.baseWeight()));
        return obj;
    }

    public static ProductData deserializeProduct(JsonObject obj) {
        Objects.requireNonNull(obj, "Product JSON object must not be null");
        int id = requireInt(obj, "id");
        String type = requireString(obj, "type");
        String name = requireString(obj, "name");
        String category = requireString(obj, "category");
        BigDecimal price = requireBigDecimal(obj, "price");
        double weight = requireDouble(obj, "weight");
        BigDecimal basePrice = requireBigDecimal(obj, "basePrice");
        double baseWeight = requireDouble(obj, "baseWeight");
        return new ProductData(id, type, name, category, price, weight, basePrice, baseWeight);
    }

    public static JsonObject serializeWarehouseStock(WarehouseStockData stock) {
        Objects.requireNonNull(stock, "WarehouseStockData must not be null");
        JsonObject obj = new JsonObject();
        obj.addProperty("warehouseId", stock.warehouseId());
        obj.addProperty("productId", stock.productId());
        obj.addProperty("quantity", stock.quantity());
        obj.addProperty("reservedQuantity", stock.reservedQuantity());
        return obj;
    }

    public static WarehouseStockData deserializeWarehouseStock(JsonObject obj) {
        Objects.requireNonNull(obj, "WarehouseStock JSON object must not be null");
        String warehouseId = requireString(obj, "warehouseId");
        int productId = requireInt(obj, "productId");
        int quantity = requireInt(obj, "quantity");
        int reservedQuantity = requireInt(obj, "reservedQuantity");
        return new WarehouseStockData(warehouseId, productId, quantity, reservedQuantity);
    }

    public static JsonObject serializeOrderItem(OrderItemData item) {
        Objects.requireNonNull(item, "OrderItemData must not be null");
        JsonObject obj = new JsonObject();
        obj.addProperty("productId", item.productId());
        obj.addProperty("quantity", item.quantity());
        obj.addProperty("priceAtOrder", item.priceAtOrder().toPlainString());
        return obj;
    }

    public static OrderItemData deserializeOrderItem(JsonObject obj) {
        Objects.requireNonNull(obj, "OrderItem JSON object must not be null");
        int productId = requireInt(obj, "productId");
        int quantity = requireInt(obj, "quantity");
        BigDecimal priceAtOrder = requireBigDecimal(obj, "priceAtOrder");
        return new OrderItemData(productId, quantity, priceAtOrder);
    }

    public static JsonObject serializeDiscount(DiscountData discount) {
        Objects.requireNonNull(discount, "DiscountData must not be null");
        JsonObject obj = new JsonObject();
        obj.addProperty("type", discount.type());
        if (discount.percent() != null) {
            obj.addProperty("percent", discount.percent().toPlainString());
        }
        if (discount.cashbackRate() != null) {
            obj.addProperty("cashbackRate", discount.cashbackRate().toPlainString());
        }
        obj.addProperty("isActive", discount.isActive());
        if (discount.validUntil() != null) {
            obj.addProperty("validUntil", discount.validUntil());
        }
        if (discount.giftProductId() != null) {
            obj.addProperty("giftProductId", discount.giftProductId());
        }
        if (discount.giftQuantity() != null) {
            obj.addProperty("giftQuantity", discount.giftQuantity());
        }
        return obj;
    }

    public static DiscountData deserializeDiscount(JsonObject obj) {
        Objects.requireNonNull(obj, "Discount JSON object must not be null");
        String type = requireString(obj, "type");
        BigDecimal percent = optionalBigDecimal(obj, "percent");
        BigDecimal cashbackRate = optionalBigDecimal(obj, "cashbackRate");
        boolean isActive = requireIsActive(obj);
        String validUntil = optionalString(obj, "validUntil");
        Integer giftProductId = optionalInt(obj, "giftProductId");
        Integer giftQuantity = optionalInt(obj, "giftQuantity");
        return new DiscountData(type, percent, cashbackRate, isActive, validUntil, giftProductId, giftQuantity);
    }

    public static JsonObject serializeOrder(OrderData order) {
        Objects.requireNonNull(order, "OrderData must not be null");
        JsonObject obj = new JsonObject();
        obj.addProperty("id", order.id());
        obj.addProperty("customer", order.customer());

        JsonArray itemsArray = new JsonArray();
        for (OrderItemData item : order.items()) {
            itemsArray.add(serializeOrderItem(item));
        }
        obj.add("items", itemsArray);

        obj.addProperty("status", order.status());
        if (order.deliveryType() != null) {
            obj.addProperty("deliveryType", order.deliveryType());
        }

        JsonArray discountsArray = new JsonArray();
        for (DiscountData discount : order.appliedDiscounts()) {
            discountsArray.add(serializeDiscount(discount));
        }
        obj.add("appliedDiscounts", discountsArray);

        obj.addProperty("itemsPrice", order.itemsPrice().toPlainString());
        obj.addProperty("deliveryCost", order.deliveryCost().toPlainString());
        obj.addProperty("bonusAmount", order.bonusAmount().toPlainString());
        obj.addProperty("createdAt", order.createdAt());

        JsonObject reservedObj = new JsonObject();
        for (Map.Entry<Integer, Integer> entry : order.reservedQuantities().entrySet()) {
            reservedObj.addProperty(String.valueOf(entry.getKey()), entry.getValue());
        }
        obj.add("reservedQuantities", reservedObj);
        return obj;
    }

    public static OrderData deserializeOrder(JsonObject obj) {
        Objects.requireNonNull(obj, "Order JSON object must not be null");
        int id = requireInt(obj, "id");
        String customer = requireString(obj, "customer");

        List<OrderItemData> items = new ArrayList<>();
        for (JsonElement element : requireArray(obj, "items")) {
            items.add(deserializeOrderItem(asObject(element, "order item")));
        }

        String status = requireString(obj, "status");
        String deliveryType = optionalString(obj, "deliveryType");

        List<DiscountData> appliedDiscounts = new ArrayList<>();
        for (JsonElement element : requireArray(obj, "appliedDiscounts")) {
            appliedDiscounts.add(deserializeDiscount(asObject(element, "applied discount")));
        }

        BigDecimal itemsPrice = requireBigDecimal(obj, "itemsPrice");
        BigDecimal deliveryCost = requireBigDecimal(obj, "deliveryCost");
        BigDecimal bonusAmount = requireBigDecimal(obj, "bonusAmount");
        String createdAt = requireString(obj, "createdAt");

        JsonObject reservedObj = requireObject(obj, "reservedQuantities");
        Map<Integer, Integer> reservedQuantities = new LinkedHashMap<>();
        for (String key : reservedObj.keySet()) {
            int productId;
            try {
                productId = Integer.parseInt(key);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Expected integer product id in reservedQuantities, got: " + key, e);
            }
            int qty = requireInt(reservedObj, key);
            reservedQuantities.put(productId, qty);
        }

        return new OrderData(
                id,
                customer,
                items,
                status,
                deliveryType,
                appliedDiscounts,
                itemsPrice,
                deliveryCost,
                bonusAmount,
                createdAt,
                reservedQuantities);
    }

    public static JsonObject serializeShopSettings(ShopSettingsData settings) {
        Objects.requireNonNull(settings, "ShopSettingsData must not be null");
        JsonObject obj = new JsonObject();
        obj.addProperty("maxActiveOrders", settings.maxActiveOrders());
        obj.addProperty("warehouseLoadLimit", settings.warehouseLoadLimit());
        obj.addProperty("defaultDeliveryType", settings.defaultDeliveryType());
        obj.addProperty("region", settings.region());
        obj.addProperty("vatRate", settings.vatRate().toPlainString());
        return obj;
    }

    public static ShopSettingsData deserializeShopSettings(JsonObject obj) {
        Objects.requireNonNull(obj, "ShopSettings JSON object must not be null");
        int maxActiveOrders = requireInt(obj, "maxActiveOrders");
        int warehouseLoadLimit = requireInt(obj, "warehouseLoadLimit");
        String defaultDeliveryType = requireString(obj, "defaultDeliveryType");
        String region = requireString(obj, "region");
        BigDecimal vatRate = requireBigDecimal(obj, "vatRate");
        return new ShopSettingsData(maxActiveOrders, warehouseLoadLimit, defaultDeliveryType, region, vatRate);
    }

    private static double normalizeZero(double value) {
        return value == 0.0 ? 0.0 : value;
    }

    private static JsonElement requireElement(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            throw new IllegalArgumentException("Missing required field '" + key + "'");
        }
        return obj.get(key);
    }

    private static JsonObject requireObject(JsonObject obj, String key) {
        JsonElement el = requireElement(obj, key);
        if (!el.isJsonObject()) {
            throw new IllegalArgumentException("Expected JSON object for '" + key + "'");
        }
        return el.getAsJsonObject();
    }

    private static JsonObject asObject(JsonElement el, String label) {
        if (el == null || !el.isJsonObject()) {
            throw new IllegalArgumentException("Expected JSON object for " + label);
        }
        return el.getAsJsonObject();
    }

    private static JsonArray requireArray(JsonObject obj, String key) {
        JsonElement el = requireElement(obj, key);
        if (!el.isJsonArray()) {
            throw new IllegalArgumentException("Expected JSON array for '" + key + "'");
        }
        return el.getAsJsonArray();
    }

    private static String requireString(JsonObject obj, String key) {
        JsonElement el = requireElement(obj, key);
        if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Expected string for '" + key + "'");
        }
        return el.getAsString();
    }

    private static String optionalString(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        JsonElement el = obj.get(key);
        if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isString()) {
            throw new IllegalArgumentException("Expected string for '" + key + "'");
        }
        return el.getAsString();
    }

    private static int requireInt(JsonObject obj, String key) {
        JsonElement el = requireElement(obj, key);
        return parseExactInt(el, key);
    }

    private static Integer optionalInt(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        return parseExactInt(obj.get(key), key);
    }

    private static int parseExactInt(JsonElement el, String key) {
        if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected integer for '" + key + "'");
        }
        try {
            return new BigDecimal(el.getAsJsonPrimitive().getAsString()).intValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            throw new IllegalArgumentException("Expected exact integer for '" + key + "', got: " + el, e);
        }
    }

    private static double requireDouble(JsonObject obj, String key) {
        JsonElement el = requireElement(obj, key);
        if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
            throw new IllegalArgumentException("Expected number for '" + key + "'");
        }
        double value = el.getAsDouble();
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException("Expected finite number for '" + key + "'");
        }
        return value;
    }

    private static boolean requireIsActive(JsonObject obj) {
        JsonElement el = requireElement(obj, "isActive");
        if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException("Expected boolean for 'isActive'");
        }
        return el.getAsBoolean();
    }

    private static BigDecimal requireBigDecimal(JsonObject obj, String key) {
        JsonElement el = requireElement(obj, key);
        return parseBigDecimal(el, key);
    }

    private static BigDecimal optionalBigDecimal(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) {
            return null;
        }
        return parseBigDecimal(obj.get(key), key);
    }

    private static BigDecimal parseBigDecimal(JsonElement el, String key) {
        if (!el.isJsonPrimitive()) {
            throw new IllegalArgumentException("Expected decimal value for '" + key + "'");
        }
        JsonPrimitive primitive = el.getAsJsonPrimitive();
        if (!primitive.isString() && !primitive.isNumber()) {
            throw new IllegalArgumentException("Expected decimal value for '" + key + "'");
        }
        try {
            return new BigDecimal(primitive.getAsString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid decimal for '" + key + "': " + el, e);
        }
    }
}
