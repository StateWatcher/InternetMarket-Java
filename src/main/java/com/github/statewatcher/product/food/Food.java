package com.github.statewatcher.product.food;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;

public abstract class Food extends Product {
    protected Food(String name, BigDecimal price, int quantity, double weight) {
        super(name, price, quantity, weight, Category.FOOD);
    }

    protected Food(Food other) {
        super(other);
    }
}
