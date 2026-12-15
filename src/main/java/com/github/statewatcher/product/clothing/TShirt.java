package com.github.statewatcher.product.clothing;

import java.math.BigDecimal;

public class TShirt extends Clothing {
    public TShirt(String name, BigDecimal price, double weight) {
        super(name, price, weight);
    }

    public TShirt(int id, String name, BigDecimal price, double weight) {
        super(id, name, price, weight);
    }

    public TShirt(TShirt other) {
        super(other);
    }

    @Override
    public TShirt clone() {
        return new TShirt(this);
    }

    @Override
    public String getTypeKey() {
        return "tshirt";
    }
}
