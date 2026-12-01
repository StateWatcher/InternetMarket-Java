package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class ShowOrdersCommand implements Command {
    private final ShopFacade facade;

    public ShowOrdersCommand(ShopFacade facade) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
    }

    @Override
    public String execute() {
        return facade.formatOrders();
    }
}
