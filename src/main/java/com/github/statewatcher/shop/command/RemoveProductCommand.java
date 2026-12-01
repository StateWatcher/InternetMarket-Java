package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class RemoveProductCommand implements Command {
    private final ShopFacade facade;
    private final int productId;

    public RemoveProductCommand(ShopFacade facade, int productId) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.productId = productId;
    }

    @Override
    public String execute() {
        facade.removeProduct(productId);
        return "Товар #" + productId + " удалён со склада main";
    }
}
