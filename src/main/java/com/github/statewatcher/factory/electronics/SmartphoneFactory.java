package com.github.statewatcher.factory.electronics;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.electronics.Smartphone;

import java.math.BigDecimal;

public class SmartphoneFactory extends ElectronicsFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, int quantity, double weight) {
        return new Smartphone(name, price, quantity, weight);
    }
}
