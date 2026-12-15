package com.github.statewatcher.product.electronics;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;

public abstract class Electronics extends Product {
    protected Electronics(String name, BigDecimal price, double weight) {
        super(name, price, weight, Category.ELECTRONICS);
    }

    protected Electronics(int id, String name, BigDecimal price, double weight) {
        super(id, name, price, weight, Category.ELECTRONICS);
    }

    protected Electronics(Electronics other) {
        super(other);
    }
}
