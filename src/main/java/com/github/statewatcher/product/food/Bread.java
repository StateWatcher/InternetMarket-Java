package com.github.statewatcher.product.food;

import java.math.BigDecimal;

public class Bread extends Food {
    public Bread(String name, BigDecimal price, int quantity, double weight) {
        super(name, price, quantity, weight);
    }

    public Bread(Bread other) {
        super(other);
    }

    @Override
    public Bread clone() {
        return new Bread(this);
    }
}
