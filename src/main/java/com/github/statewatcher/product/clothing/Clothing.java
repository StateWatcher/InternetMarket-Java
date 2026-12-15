package com.github.statewatcher.product.clothing;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;

public abstract class Clothing extends Product {
    protected Clothing(String name, BigDecimal price, double weight) {
        super(name, price, weight, Category.CLOTHING);
    }

    protected Clothing(int id, String name, BigDecimal price, double weight) {
        super(id, name, price, weight, Category.CLOTHING);
    }

    protected Clothing(Clothing other) {
        super(other);
    }
}
