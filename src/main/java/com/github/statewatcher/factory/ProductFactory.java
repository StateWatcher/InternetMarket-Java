package com.github.statewatcher.factory;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.ProductType;

import java.math.BigDecimal;

public abstract class ProductFactory {
    public abstract Product createProduct(String name, BigDecimal price, int quantity, double weight);

    protected abstract Category getCategory();

    public Product createProduct(String name, int quantity) {
        ProductType type = ProductType.getType(getCategory());
        return createProduct(name, type.getBasePrice(), quantity, type.getBaseWeight());
    }
}
