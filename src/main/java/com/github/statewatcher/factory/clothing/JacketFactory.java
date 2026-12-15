package com.github.statewatcher.factory.clothing;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.clothing.Jacket;

import java.math.BigDecimal;

public class JacketFactory extends ClothingFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, double weight) {
        return new Jacket(name, price, weight);
    }

    @Override
    public Product createProductWithId(int id, String name, BigDecimal price, double weight) {
        return new Jacket(id, name, price, weight);
    }
}
