package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class SetSettingCommand implements Command {
    private final ShopFacade facade;
    private final String key;
    private final String value;

    public SetSettingCommand(ShopFacade facade, String key, String value) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.key = Objects.requireNonNull(key, "Setting key must not be null");
        this.value = Objects.requireNonNull(value, "Setting value must not be null");
    }

    @Override
    public String execute() {
        facade.updateSetting(key, value);
        return "Настройка обновлена (" + key + " = " + value + "). Текущие настройки: " + facade.getSettings();
    }
}
