package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class ShowProductsCommand implements Command {
    private final ShopFacade facade;

    public ShowProductsCommand(ShopFacade facade) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
    }

    @Override
    public String execute() {
        return facade.formatProducts();
    }
}
