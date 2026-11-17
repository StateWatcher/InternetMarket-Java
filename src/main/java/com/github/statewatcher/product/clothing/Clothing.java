package com.github.statewatcher.product.clothing;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;

public abstract class Clothing extends Product {
    protected Clothing(String name, BigDecimal price, int quantity, double weight) {
        super(name, price, quantity, weight, Category.CLOTHING);
    }

    protected Clothing(Clothing other) {
        super(other);
    }
}
