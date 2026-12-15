package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.command.SaveShopCommand;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.List;

public class SaveShopHandler extends CommandHandler {
    public SaveShopHandler(ShopFacade facade) {
        super(facade);
    }

    @Override
    public Command handle(List<String> tokens) {
        String cmd = lower(tokens.get(0));
        if (!"save".equals(cmd)) {
            return passToNext(tokens);
        }
        if (tokens.size() != 2 || tokens.get(1).isBlank()) {
            throw new InvalidCommandArgumentsException("Usage: save <filename>");
        }
        return new SaveShopCommand(facade, tokens.get(1));
    }
}
