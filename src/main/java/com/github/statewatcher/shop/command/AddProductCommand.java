package com.github.statewatcher.shop.command;

import com.github.statewatcher.product.Product;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.math.BigDecimal;
import java.util.Objects;

public class AddProductCommand implements Command {
    private final ShopFacade facade;
    private final String type;
    private final String name;
    private final BigDecimal price;
    private final double weight;
    private final int quantity;

    public AddProductCommand(ShopFacade facade, String type, String name, BigDecimal price, double weight, int quantity) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.type = Objects.requireNonNull(type, "Type must not be null");
        this.name = Objects.requireNonNull(name, "Name must not be null");
        this.price = Objects.requireNonNull(price, "Price must not be null");
        this.weight = weight;
        this.quantity = quantity;
    }

    @Override
    public String execute() {
        Product product = facade.addProduct(type, name, price, weight, quantity);
        return "Добавлен товар #" + product.getId() + ": " + product.getName()
                + ", " + product.getPrice() + " руб., " + product.getWeight()
                + " кг, " + quantity + " шт.";
    }
}
