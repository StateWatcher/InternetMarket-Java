package com.github.statewatcher.product.clothing;

import java.math.BigDecimal;

public class Jacket extends Clothing {
    public Jacket(String name, BigDecimal price, double weight) {
        super(name, price, weight);
    }

    public Jacket(Jacket other) {
        super(other);
    }

    @Override
    public Jacket clone() {
        return new Jacket(this);
    }
}
