package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.command.LoadShopCommand;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.List;

public class LoadShopHandler extends CommandHandler {
    public LoadShopHandler(ShopFacade facade) {
        super(facade);
    }

    @Override
    public Command handle(List<String> tokens) {
        String cmd = lower(tokens.get(0));
        if (!"load".equals(cmd)) {
            return passToNext(tokens);
        }
        if (tokens.size() != 2 || tokens.get(1).isBlank()) {
            throw new InvalidCommandArgumentsException("Usage: load <filename>");
        }
        return new LoadShopCommand(facade, tokens.get(1));
    }
}
