package com.github.statewatcher.factory.electronics;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.electronics.Laptop;

import java.math.BigDecimal;

public class LaptopFactory extends ElectronicsFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, int quantity, double weight) {
        return new Laptop(name, price, quantity, weight);
    }
}
