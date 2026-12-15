package com.github.statewatcher.factory.food;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.food.Bread;

import java.math.BigDecimal;

public class BreadFactory extends FoodFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, double weight) {
        return new Bread(name, price, weight);
    }

    @Override
    public Product createProductWithId(int id, String name, BigDecimal price, double weight) {
        return new Bread(id, name, price, weight);
    }
}
