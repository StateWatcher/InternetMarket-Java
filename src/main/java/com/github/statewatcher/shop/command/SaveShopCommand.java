package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class SaveShopCommand implements Command {
    private final ShopFacade facade;
    private final String filename;

    public SaveShopCommand(ShopFacade facade, String filename) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.filename = Objects.requireNonNull(filename, "Filename must not be null");
    }

    @Override
    public String execute() {
        facade.saveShop(filename);
        return "Состояние магазина сохранено в файл: " + filename;
    }
}
