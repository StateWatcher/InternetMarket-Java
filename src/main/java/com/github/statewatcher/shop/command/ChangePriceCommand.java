package com.github.statewatcher.shop.command;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.math.BigDecimal;
import java.util.Objects;

public class ChangePriceCommand implements Command {
    private final ShopFacade facade;
    private final int productId;
    private final BigDecimal newPrice;

    public ChangePriceCommand(ShopFacade facade, int productId, BigDecimal newPrice) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.productId = productId;
        this.newPrice = Objects.requireNonNull(newPrice, "New price must not be null");
    }

    @Override
    public String execute() {
        Product product = facade.changePrice(productId, newPrice);
        return "Цена товара #" + product.getId() + " (" + product.getName() + ") изменена на " + product.getPrice() + " руб.";
    }
}
