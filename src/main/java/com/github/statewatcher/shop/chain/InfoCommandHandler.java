package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.*;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.List;

public class InfoCommandHandler extends CommandHandler {
    public InfoCommandHandler(ShopFacade facade) {
        super(facade);
    }

    @Override
    public Command handle(List<String> tokens) {
        String cmd = lower(tokens.get(0));
        return switch (cmd) {
            case "products", "warehouse" -> {
                ensureNoArgs(tokens, cmd);
                yield new ShowProductsCommand(facade);
            }
            case "orders" -> {
                ensureNoArgs(tokens, "orders");
                yield new ShowOrdersCommand(facade);
            }
            case "stats", "status" -> {
                ensureNoArgs(tokens, cmd);
                yield new ShowStatisticsCommand(facade);
            }
            case "help" -> {
                ensureNoArgs(tokens, "help");
                yield new HelpCommand();
            }
            default -> passToNext(tokens);
        };
    }

    private static void ensureNoArgs(List<String> tokens, String commandName) {
        if (tokens.size() != 1) {
            throw new InvalidCommandArgumentsException("Command '" + commandName + "' does not take arguments");
        }
    }
}
