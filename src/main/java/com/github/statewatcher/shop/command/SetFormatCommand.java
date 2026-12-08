package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class SetFormatCommand implements Command {
    private final ShopFacade facade;
    private final String format;

    public SetFormatCommand(ShopFacade facade, String format) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.format = Objects.requireNonNull(format, "Format must not be null");
    }

    @Override
    public String execute() {
        facade.setFormatter(format);
        return "Формат логирования переключён на " + format;
    }
}
