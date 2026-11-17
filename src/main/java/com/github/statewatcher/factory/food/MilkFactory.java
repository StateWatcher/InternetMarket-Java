package com.github.statewatcher.factory.food;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.food.Milk;

import java.math.BigDecimal;

public class MilkFactory extends FoodFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, int quantity, double weight) {
        return new Milk(name, price, quantity, weight);
    }
}
