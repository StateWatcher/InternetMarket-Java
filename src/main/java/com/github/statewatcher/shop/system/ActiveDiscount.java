package com.github.statewatcher.shop.system;

import com.github.statewatcher.order.discount.*;
import com.github.statewatcher.serialization.dto.DiscountData;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;

public class ActiveDiscount {
    private static final BigDecimal DEFAULT_PERCENT = BigDecimal.TEN;
    private static final BigDecimal DEFAULT_CASHBACK = BigDecimal.valueOf(5);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final String type;
    private final BigDecimal percent;
    private final BigDecimal cashbackRate;
    private boolean active;
    private final Instant validUntil;

    private ActiveDiscount(
            String type,
            BigDecimal percent,
            BigDecimal cashbackRate,
            boolean active,
            Instant validUntil) {
        this.type = Objects.requireNonNull(type, "Discount type must not be null");
        this.percent = validateRate(percent, "Percent");
        this.cashbackRate = validateRate(cashbackRate, "Cashback rate");
        this.active = active;
        this.validUntil = validUntil;
    }

    public static ActiveDiscount create(String type, BigDecimal rate, Instant validUntil) {
        Objects.requireNonNull(type, "Discount type must not be null");
        String normalized = type.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "percent" -> new ActiveDiscount(
                    normalized,
                    rate != null ? rate : DEFAULT_PERCENT,
                    null,
                    true,
                    validUntil);
            case "cashback" -> new ActiveDiscount(
                    normalized,
                    null,
                    rate != null ? rate : DEFAULT_CASHBACK,
                    true,
                    validUntil);
            case "free_delivery" -> {
                if (rate != null) {
                    throw new IllegalArgumentException("free_delivery discount does not take a rate parameter");
                }
                yield new ActiveDiscount(normalized, null, null, true, validUntil);
            }
            case "gift" -> {
                if (rate != null) {
                    throw new IllegalArgumentException("gift discount does not take a rate parameter");
                }
                yield new ActiveDiscount(normalized, null, null, true, validUntil);
            }
            default -> throw new IllegalArgumentException(
                    "Unknown discount \"" + type + "\", available: percent, cashback, free_delivery, gift");
        };
    }

    public static ActiveDiscount fromData(DiscountData data) {
        Objects.requireNonNull(data, "DiscountData must not be null");
        String normalized = data.type().trim().toLowerCase(Locale.ROOT);
        Instant parsedValidUntil = data.validUntil() != null ? Instant.parse(data.validUntil()) : null;
        return switch (normalized) {
            case "percent" -> {
                if (data.percent() == null) {
                    throw new IllegalArgumentException("Percent discount requires 'percent' field");
                }
                yield new ActiveDiscount(normalized, data.percent(), null, data.isActive(), parsedValidUntil);
            }
            case "cashback" -> {
                if (data.cashbackRate() == null) {
                    throw new IllegalArgumentException("Cashback discount requires 'cashbackRate' field");
                }
                yield new ActiveDiscount(normalized, null, data.cashbackRate(), data.isActive(), parsedValidUntil);
            }
            case "free_delivery", "gift" ->
                    new ActiveDiscount(normalized, null, null, data.isActive(), parsedValidUntil);
            default -> throw new IllegalArgumentException("Unknown discount type in snapshot: " + data.type());
        };
    }

    public String getType() {
        return type;
    }

    public BigDecimal getPercent() {
        return percent;
    }

    public BigDecimal getCashbackRate() {
        return cashbackRate;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getValidUntil() {
        return validUntil;
    }

    public void deactivate() {
        this.active = false;
    }

    public boolean isApplicableNow() {
        return active && (validUntil == null || !Instant.now().isAfter(validUntil));
    }

    public Discount toDiscount() {
        return switch (type) {
            case "percent" -> new PercentDiscount(percent);
            case "cashback" -> new CashbackDiscount(cashbackRate);
            case "free_delivery" -> new FreeDeliveryDiscount();
            case "gift" -> new GiftDiscount();
            default -> throw new IllegalStateException("Unsupported discount type: " + type);
        };
    }

    public ActiveDiscount copy() {
        return new ActiveDiscount(type, percent, cashbackRate, active, validUntil);
    }

    public DiscountData toData() {
        return new DiscountData(
                type,
                percent,
                cashbackRate,
                active,
                validUntil != null ? validUntil.toString() : null);
    }

    private static BigDecimal validateRate(BigDecimal rate, String label) {
        if (rate != null && (rate.signum() < 0 || rate.compareTo(HUNDRED) > 0)) {
            throw new IllegalArgumentException(label + " must be between 0 and 100: " + rate);
        }
        return rate;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder(type);
        if (percent != null) {
            sb.append(' ').append(percent).append('%');
        }
        if (cashbackRate != null) {
            sb.append(' ').append(cashbackRate).append('%');
        }
        sb.append(active ? " [активна]" : " [неактивна]");
        if (validUntil != null) {
            sb.append(" (до ").append(validUntil).append(')');
        }
        return sb.toString();
    }
}
