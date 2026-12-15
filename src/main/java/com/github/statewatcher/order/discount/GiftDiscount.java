package com.github.statewatcher.order.discount;

import com.github.statewatcher.factory.clothing.TShirtFactory;
import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderItem;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.Objects;

public class GiftDiscount implements Discount {
    private static final Product DEFAULT_GIFT =
            new TShirtFactory().createProduct("Футболка-подарок", BigDecimal.ZERO, 0.15);

    private final OrderItem giftItem;

    public GiftDiscount() {
        this(DEFAULT_GIFT, 1);
    }

    public GiftDiscount(Product gift) {
        this(gift, 1);
    }

    public GiftDiscount(Product gift, int quantity) {
        this.giftItem = OrderItem.free(gift, quantity);
    }

    public OrderItem getGiftItem() {
        return giftItem;
    }

    @Override
    public void apply(Order order) {
        order.addItemUnchecked(giftItem);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GiftDiscount other)) {
            return false;
        }
        return giftItem.quantity() == other.giftItem.quantity()
                && giftItem.product().equals(other.giftItem.product());
    }

    @Override
    public int hashCode() {
        return Objects.hash(giftItem.product(), giftItem.quantity());
    }
}
