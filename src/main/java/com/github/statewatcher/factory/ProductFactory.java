package com.github.statewatcher.factory;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.ProductType;

import java.math.BigDecimal;

public abstract class ProductFactory {
    public abstract Product createProduct(String name, BigDecimal price, double weight);

    public abstract Product createProductWithId(int id, String name, BigDecimal price, double weight);

    protected abstract Category getCategory();

    public Product createProduct(String name) {
        ProductType type = ProductType.getType(getCategory());
        return createProduct(name, type.getBasePrice(), type.getBaseWeight());
    }
}
