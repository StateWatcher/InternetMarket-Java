package com.github.statewatcher.product.electronics;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;

public abstract class Electronics extends Product {
    protected Electronics(String name, BigDecimal price, int quantity, double weight) {
        super(name, price, quantity, weight, Category.ELECTRONICS);
    }

    protected Electronics(Electronics other) {
        super(other);
    }
}
