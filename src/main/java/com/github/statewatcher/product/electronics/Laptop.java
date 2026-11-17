package com.github.statewatcher.product.electronics;

import java.math.BigDecimal;

public class Laptop extends Electronics {
    public Laptop(String name, BigDecimal price, int quantity, double weight) {
        super(name, price, quantity, weight);
    }

    public Laptop(Laptop other) {
        super(other);
    }

    @Override
    public Laptop clone() {
        return new Laptop(this);
    }
}
