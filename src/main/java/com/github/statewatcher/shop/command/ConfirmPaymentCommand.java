package com.github.statewatcher.shop.command;

import com.github.statewatcher.order.Order;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class ConfirmPaymentCommand implements Command {
    private final ShopFacade facade;
    private final int orderId;

    public ConfirmPaymentCommand(ShopFacade facade, int orderId) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.orderId = orderId;
    }

    @Override
    public String execute() {
        Order order = facade.confirmPayment(orderId);
        return "Заказ #" + order.getId() + " оплачен. Сумма: " + order.getTotalPrice() + " руб.";
    }
}
