package com.github.statewatcher.serialization.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public record DiscountData(
        String type,
        BigDecimal percent,
        BigDecimal cashbackRate,
        boolean isActive,
        String validUntil,
        Integer giftProductId,
        Integer giftQuantity) {
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    public DiscountData {
        Objects.requireNonNull(type, "Discount type must not be null");
        if (type.isBlank()) {
            throw new IllegalArgumentException("Discount type must not be blank");
        }
        validateRate(percent, "Percent");
        validateRate(cashbackRate, "Cashback rate");
        if (validUntil != null) {
            if (validUntil.isBlank()) {
                throw new IllegalArgumentException("validUntil must not be blank when present");
            }
            try {
                Instant.parse(validUntil);
            } catch (RuntimeException e) {
                throw new IllegalArgumentException("Invalid validUntil timestamp: " + validUntil, e);
            }
        }
        if ((giftProductId == null) != (giftQuantity == null)) {
            throw new IllegalArgumentException("giftProductId and giftQuantity must both be present or both null");
        }
        if (giftProductId != null && giftProductId < 0) {
            throw new IllegalArgumentException("giftProductId must be non-negative: " + giftProductId);
        }
        if (giftQuantity != null && giftQuantity <= 0) {
            throw new IllegalArgumentException("giftQuantity must be positive: " + giftQuantity);
        }
    }

    public DiscountData(
            String type,
            BigDecimal percent,
            BigDecimal cashbackRate,
            boolean isActive,
            String validUntil) {
        this(type, percent, cashbackRate, isActive, validUntil, null, null);
    }

    private static void validateRate(BigDecimal rate, String label) {
        if (rate != null && (rate.signum() < 0 || rate.compareTo(HUNDRED) > 0)) {
            throw new IllegalArgumentException(label + " must be between 0 and 100: " + rate);
        }
    }
}
