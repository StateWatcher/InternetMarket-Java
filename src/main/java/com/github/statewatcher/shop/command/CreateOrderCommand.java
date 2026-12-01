package com.github.statewatcher.shop.command;

import com.github.statewatcher.order.Order;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public class CreateOrderCommand implements Command {
    private final ShopFacade facade;
    private final String customer;
    private final Map<Integer, Integer> productQuantities;
    private final String deliveryType;
    private final List<String> discountNames;

    public CreateOrderCommand(
            ShopFacade facade,
            String customer,
            Map<Integer, Integer> productQuantities,
            String deliveryType,
            List<String> discountNames
    ) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.customer = Objects.requireNonNull(customer, "Customer must not be null");
        this.productQuantities = new LinkedHashMap<>(Objects.requireNonNull(productQuantities, "Items must not be null"));
        this.deliveryType = Objects.requireNonNull(deliveryType, "Delivery type must not be null");
        this.discountNames = discountNames == null ? List.of() : new ArrayList<>(discountNames);
    }

    @Override
    public String execute() {
        Order order = facade.createOrder(customer, productQuantities, deliveryType, discountNames);
        return "Заказ создан (ожидает оплаты):\n" + order;
    }
}
