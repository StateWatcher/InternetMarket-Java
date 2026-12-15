package com.github.statewatcher.order.discount;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class CashbackDiscount implements Discount {
    private static final BigDecimal DEFAULT_PERCENT = BigDecimal.valueOf(5);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal percent;

    public CashbackDiscount() {
        this(DEFAULT_PERCENT);
    }

    public CashbackDiscount(BigDecimal percent) {
        Objects.requireNonNull(percent, "Percent must not be null");
        if (percent.signum() < 0 || percent.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("Percent must be between 0 and 100: " + percent);
        }
        this.percent = percent;
    }

    public BigDecimal getPercent() {
        return percent;
    }

    @Override
    public void apply(Order order) {
        BigDecimal bonus = order.getItemsPrice().multiply(percent).divide(HUNDRED, 2, RoundingMode.HALF_UP);
        order.addBonus(bonus);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CashbackDiscount other)) {
            return false;
        }
        return percent.compareTo(other.percent) == 0;
    }

    @Override
    public int hashCode() {
        return percent.stripTrailingZeros().hashCode();
    }
}
