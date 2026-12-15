package com.github.statewatcher.product.electronics;

import java.math.BigDecimal;

public class Laptop extends Electronics {
    public Laptop(String name, BigDecimal price, double weight) {
        super(name, price, weight);
    }

    public Laptop(int id, String name, BigDecimal price, double weight) {
        super(id, name, price, weight);
    }

    public Laptop(Laptop other) {
        super(other);
    }

    @Override
    public Laptop clone() {
        return new Laptop(this);
    }

    @Override
    public String getTypeKey() {
        return "laptop";
    }
}
