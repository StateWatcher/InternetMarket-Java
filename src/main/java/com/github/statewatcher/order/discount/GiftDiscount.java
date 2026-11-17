package com.github.statewatcher.order.discount;

import com.github.statewatcher.order.Order;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.Objects;

public class GiftDiscount implements Discount {
    private final Product gift;

    public GiftDiscount(Product gift) {
        Objects.requireNonNull(gift, "Gift must not be null");
        this.gift = gift.clone();
        this.gift.setPrice(BigDecimal.ZERO);
    }

    @Override
    public void apply(Order order) {
        order.addItemUnchecked(gift.clone());
    }
}
