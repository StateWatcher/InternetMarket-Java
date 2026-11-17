package com.github.statewatcher.factory.food;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.food.Bread;

import java.math.BigDecimal;

public class BreadFactory extends FoodFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, int quantity, double weight) {
        return new Bread(name, price, quantity, weight);
    }
}
