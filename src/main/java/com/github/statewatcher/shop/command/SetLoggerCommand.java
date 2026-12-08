package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class SetLoggerCommand implements Command {
    private final ShopFacade facade;
    private final String type;
    private final String filePath;

    public SetLoggerCommand(ShopFacade facade, String type, String filePath) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.type = Objects.requireNonNull(type, "Logger type must not be null");
        this.filePath = filePath;
    }

    @Override
    public String execute() {
        facade.setLogger(type, filePath);
        if ("file".equalsIgnoreCase(type)) {
            return "Логгер переключён на file: " + filePath;
        }
        return "Логгер переключён на " + type;
    }
}
