package com.github.statewatcher.product.food;

import java.math.BigDecimal;

public class Milk extends Food {
    public Milk(String name, BigDecimal price, int quantity, double weight) {
        super(name, price, quantity, weight);
    }

    public Milk(Milk other) {
        super(other);
    }

    @Override
    public Milk clone() {
        return new Milk(this);
    }
}
