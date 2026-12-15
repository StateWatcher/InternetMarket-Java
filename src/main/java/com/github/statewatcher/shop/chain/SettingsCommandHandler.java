package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.command.SetSettingCommand;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.List;

public class SettingsCommandHandler extends CommandHandler {
    public SettingsCommandHandler(ShopFacade facade) {
        super(facade);
    }

    @Override
    public Command handle(List<String> tokens) {
        String cmd = lower(tokens.get(0));
        if (!"set_setting".equals(cmd)) {
            return passToNext(tokens);
        }
        if (tokens.size() != 3 || tokens.get(1).isBlank() || tokens.get(2).isBlank()) {
            throw new InvalidCommandArgumentsException("Usage: set_setting <key> <value>");
        }
        return new SetSettingCommand(facade, tokens.get(1), tokens.get(2));
    }
}
