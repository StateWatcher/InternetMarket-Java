package com.github.statewatcher.attribute;

import java.math.BigDecimal;
import java.util.Objects;

public class Price {
    private final BigDecimal value;


    public Price(BigDecimal value) {
        this.value = validate(value);
    }

    public Price(Price other) {
        this.value = other.value;
    }

    public BigDecimal getValue() {
        return value;
    }

    private static BigDecimal validate(BigDecimal value) {
        Objects.requireNonNull(value, "Price must not be null");
        if (value.signum() < 0) {
            throw new IllegalArgumentException("Price must be non-negative: " + value);
        }
        return value;
    }

}
