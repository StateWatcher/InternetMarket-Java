package com.github.statewatcher.factory.electronics;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.electronics.Smartphone;

import java.math.BigDecimal;

public class SmartphoneFactory extends ElectronicsFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, double weight) {
        return new Smartphone(name, price, weight);
    }

    @Override
    public Product createProductWithId(int id, String name, BigDecimal price, double weight) {
        return new Smartphone(id, name, price, weight);
    }
}
