package com.github.statewatcher.factory.clothing;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.product.clothing.TShirt;

import java.math.BigDecimal;

public class TShirtFactory extends ClothingFactory {
    @Override
    public Product createProduct(String name, BigDecimal price, int quantity, double weight) {
        return new TShirt(name, price, quantity, weight);
    }
}
