package com.github.statewatcher.product.food;

import java.math.BigDecimal;

public class Milk extends Food {
    public Milk(String name, BigDecimal price, double weight) {
        super(name, price, weight);
    }

    public Milk(int id, String name, BigDecimal price, double weight) {
        super(id, name, price, weight);
    }

    public Milk(Milk other) {
        super(other);
    }

    @Override
    public Milk clone() {
        return new Milk(this);
    }

    @Override
    public String getTypeKey() {
        return "milk";
    }
}
