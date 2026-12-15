package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;
import com.github.statewatcher.shop.system.ActiveDiscount;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;

public class ActivateDiscountCommand implements Command {
    private final ShopFacade facade;
    private final String type;
    private final BigDecimal rate;
    private final Instant validUntil;

    public ActivateDiscountCommand(ShopFacade facade, String type, BigDecimal rate, Instant validUntil) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.type = Objects.requireNonNull(type, "Discount type must not be null");
        this.rate = rate;
        this.validUntil = validUntil;
    }

    @Override
    public String execute() {
        ActiveDiscount activated = facade.activateDiscount(type, rate, validUntil);
        return "Акция активирована: " + activated;
    }
}
