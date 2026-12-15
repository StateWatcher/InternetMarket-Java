package com.github.statewatcher.product.food;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;

public abstract class Food extends Product {
    protected Food(String name, BigDecimal price, double weight) {
        super(name, price, weight, Category.FOOD);
    }

    protected Food(int id, String name, BigDecimal price, double weight) {
        super(id, name, price, weight, Category.FOOD);
    }

    protected Food(Food other) {
        super(other);
    }
}
