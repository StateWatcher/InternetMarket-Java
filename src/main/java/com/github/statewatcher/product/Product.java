package com.github.statewatcher.product;

import com.github.statewatcher.attribute.Price;
import com.github.statewatcher.attribute.Quantity;
import com.github.statewatcher.attribute.Weight;
import com.github.statewatcher.warehouse.Warehouse;

import java.math.BigDecimal;
import java.util.Objects;

public abstract class Product {
    private static int nextId = 0;
    private final int id;
    private final String name;
    private Price currentPrice;
    private final Quantity quantity;
    private final Weight weight;
    private final ProductType productType;
    private Warehouse warehouse;

    protected Product(String name, BigDecimal currentPrice, int quantity, double weight, Category category) {
        this.id = nextId++;
        this.name = name;
        this.currentPrice = new Price(currentPrice);
        this.quantity = new Quantity(quantity);
        this.weight = new Weight(weight);
        this.productType = ProductType.getType(category);
    }

    protected Product(Product other) {
        this.id = nextId++;
        this.name = other.name;
        this.currentPrice = new Price(other.currentPrice);
        this.weight = new Weight(other.weight);
        this.quantity = new Quantity(other.quantity);
        this.warehouse = null;
        this.productType = other.productType;
    }

    public abstract Product clone();

    public int getId() {
        return id;
    }

    public Category getCategory() {
        return productType.getCategory();
    }

    public BigDecimal getPrice() {
        return currentPrice.getValue();
    }

    public BigDecimal getTotalPrice() {
        return this.getPrice().multiply(BigDecimal.valueOf(quantity.getValue()));
    }

    public double getWeight() {
        return this.weight.getValue();
    }

    public double getTotalWeight() {
        return this.getWeight() * getQuantity();
    }

    public int getQuantity() {
        return quantity.getValue();
    }

    public Warehouse getWarehouse() {
        return warehouse;
    }

    public String getName() {
        return name;
    }

    public void setWarehouse(Warehouse warehouse) {
        this.warehouse = warehouse;
    }

    public void changeQuantity(int delta) {
        this.quantity.change(delta);
    }

    public void setPrice(BigDecimal newPrice) {
        this.currentPrice = new Price(newPrice);
    }

    public void transferTo(Warehouse targetWarehouse) {
        Objects.requireNonNull(targetWarehouse, "Target warehouse must not be null");
        if (this.warehouse == null) {
            throw new IllegalStateException("Product must be in a warehouse to be transferred");
        }
        if (this.warehouse == targetWarehouse) {
            return;
        }
        if (targetWarehouse.isFull()) {
            throw new IllegalStateException("Target warehouse is full");
        }
        this.warehouse.removeById(this.id);
        targetWarehouse.addProduct(this);
    }
}