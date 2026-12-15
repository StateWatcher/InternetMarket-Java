package com.github.statewatcher.product;

import com.github.statewatcher.attribute.Price;
import com.github.statewatcher.attribute.Weight;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class Product {
    private static int nextId = 0;
    private final int id;
    private final String name;
    private Price currentPrice;
    private final Weight weight;
    private final ProductType productType;

    protected Product(String name, BigDecimal currentPrice, double weight, Category category) {
        this.id = nextId++;
        this.name = Objects.requireNonNull(name, "Product name must not be null");
        this.currentPrice = new Price(currentPrice);
        this.weight = new Weight(weight);
        this.productType = ProductType.getType(category);
    }

    protected Product(int id, String name, BigDecimal currentPrice, double weight, Category category) {
        if (id < 0) {
            throw new IllegalArgumentException("Product id must be non-negative: " + id);
        }
        this.id = id;
        if (id >= nextId) {
            nextId = id + 1;
        }
        this.name = Objects.requireNonNull(name, "Product name must not be null");
        this.currentPrice = new Price(currentPrice);
        this.weight = new Weight(weight);
        this.productType = ProductType.getType(category);
    }

    protected Product(Product other) {
        this.id = nextId++;
        this.name = other.name;
        this.currentPrice = new Price(other.currentPrice);
        this.weight = new Weight(other.weight);
        this.productType = other.productType;
    }

    public abstract Product clone();

    public abstract String getTypeKey();

    public ProductType getProductType() {
        return productType;
    }

    public int getId() {
        return id;
    }

    public Category getCategory() {
        return productType.getCategory();
    }

    public BigDecimal getPrice() {
        return currentPrice.getValue();
    }

    public double getWeight() {
        return this.weight.getValue();
    }

    public String getName() {
        return name;
    }

    public void setPrice(BigDecimal newPrice) {
        this.currentPrice = new Price(newPrice);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Product other)) {
            return false;
        }
        return id == other.id;
    }

    @Override
    public int hashCode() {
        return Integer.hashCode(id);
    }

    @Override
    public String toString() {
        return "Product{#" + id + " " + name + " (" + getCategory().getValue()
                + "), price=" + getPrice() + ", weight=" + getWeight() + "}";
    }
}