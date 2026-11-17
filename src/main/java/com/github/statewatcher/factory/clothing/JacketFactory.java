package com.github.statewatcher.factory.clothing;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.clothing.Jacket;

import java.math.BigDecimal;

public class JacketFactory extends ClothingFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, int quantity, double weight) {
        return new Jacket(name, price, quantity, weight);
    }
}
