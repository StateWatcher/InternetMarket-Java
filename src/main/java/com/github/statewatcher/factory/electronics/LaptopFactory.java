package com.github.statewatcher.factory.electronics;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.electronics.Laptop;

import java.math.BigDecimal;

public class LaptopFactory extends ElectronicsFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, double weight) {
        return new Laptop(name, price, weight);
    }

    @Override
    public Product createProductWithId(int id, String name, BigDecimal price, double weight) {
        return new Laptop(id, name, price, weight);
    }
}
