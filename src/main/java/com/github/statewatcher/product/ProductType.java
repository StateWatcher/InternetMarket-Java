package com.github.statewatcher.product;

import com.github.statewatcher.attribute.Price;
import com.github.statewatcher.attribute.Weight;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

public class ProductType {
    private static final Map<Category, ProductType> productTypes = new HashMap<>();
    private final Category category;
    private final Weight baseWeight;
    private final Price basePrice;

    static {
        productTypes.put(Category.ELECTRONICS,
                new ProductType(Category.ELECTRONICS, 0.5, new BigDecimal("10000")));
        productTypes.put(Category.CLOTHING,
                new ProductType(Category.CLOTHING, 0.4, new BigDecimal("2000")));
        productTypes.put(Category.FOOD,
                new ProductType(Category.FOOD, 1.0, new BigDecimal("100")));
    }

    private ProductType(Category category, double baseWeight, BigDecimal basePrice) {

        this.category = category;
        this.baseWeight = new Weight(baseWeight);
        this.basePrice = new Price(basePrice);
    }

    public static ProductType getType(Category category) {
        Objects.requireNonNull(category, "Category must not be null");
        ProductType productType = productTypes.get(category);
        if (productType == null) {
            throw new IllegalArgumentException("Key must be one of " + productTypes.keySet() + ", but got " + category);
        }
        return productType;
    }

    public BigDecimal getBasePrice() {
        return this.basePrice.getValue();
    }

    public double getBaseWeight() {
        return this.baseWeight.getValue();
    }

    public Category getCategory() {
        return this.category;
    }


}
