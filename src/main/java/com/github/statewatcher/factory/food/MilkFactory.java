package com.github.statewatcher.factory.food;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.food.Milk;

import java.math.BigDecimal;

public class MilkFactory extends FoodFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, double weight) {
        return new Milk(name, price, weight);
    }

    @Override
    public Product createProductWithId(int id, String name, BigDecimal price, double weight) {
        return new Milk(id, name, price, weight);
    }
}
