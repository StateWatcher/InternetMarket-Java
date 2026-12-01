package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class ChangeQuantityCommand implements Command {
    private final ShopFacade facade;
    private final int productId;
    private final int delta;

    public ChangeQuantityCommand(ShopFacade facade, int productId, int delta) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.productId = productId;
        this.delta = delta;
    }

    @Override
    public String execute() {
        int newStock = facade.changeQuantity(productId, delta);
        int available = facade.getMainWarehouse().getAvailableQuantity(productId);
        return "Остаток товара #" + productId + ": всего " + newStock + " шт., доступно " + available + " шт.";
    }
}
