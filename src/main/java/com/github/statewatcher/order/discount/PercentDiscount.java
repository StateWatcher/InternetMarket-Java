package com.github.statewatcher.order.discount;

import com.github.statewatcher.order.Order;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public class PercentDiscount implements Discount {
    private static final BigDecimal DEFAULT_PERCENT = BigDecimal.TEN;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final BigDecimal percent;

    public PercentDiscount() {
        this(DEFAULT_PERCENT);
    }

    public PercentDiscount(BigDecimal percent) {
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
        BigDecimal remainingShare = HUNDRED.subtract(percent);
        BigDecimal newItemsPrice = order.getItemsPrice()
                .multiply(remainingShare)
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
        order.setItemsPrice(newItemsPrice);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PercentDiscount other)) {
            return false;
        }
        return percent.compareTo(other.percent) == 0;
    }

    @Override
    public int hashCode() {
        return percent.stripTrailingZeros().hashCode();
    }
}
