package com.github.statewatcher.product.clothing;

import java.math.BigDecimal;

public class Jacket extends Clothing {
    public Jacket(String name, BigDecimal price, int quantity, double weight) {
        super(name, price, quantity, weight);
    }

    public Jacket(Jacket other) {
        super(other);
    }

    @Override
    public Jacket clone() {
        return new Jacket(this);
    }
}
