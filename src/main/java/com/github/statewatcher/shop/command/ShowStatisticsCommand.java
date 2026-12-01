package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class ShowStatisticsCommand implements Command {
    private final ShopFacade facade;

    public ShowStatisticsCommand(ShopFacade facade) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
    }

    @Override
    public String execute() {
        return facade.formatStatistics();
    }
}
