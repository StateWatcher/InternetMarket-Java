package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;
import com.github.statewatcher.shop.system.ActiveDiscount;

import java.util.Objects;

public class DeactivateDiscountCommand implements Command {
    private final ShopFacade facade;
    private final String type;

    public DeactivateDiscountCommand(ShopFacade facade, String type) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.type = Objects.requireNonNull(type, "Discount type must not be null");
    }

    @Override
    public String execute() {
        ActiveDiscount deactivated = facade.deactivateDiscount(type);
        return "Акция отключена: " + deactivated;
    }
}
