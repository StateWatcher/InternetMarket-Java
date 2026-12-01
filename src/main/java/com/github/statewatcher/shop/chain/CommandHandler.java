package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

public abstract class CommandHandler {
    protected final ShopFacade facade;
    private CommandHandler next;

    protected CommandHandler(ShopFacade facade) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
    }

    public CommandHandler setNext(CommandHandler next) {
        this.next = next;
        return next;
    }

    public abstract Command handle(List<String> tokens);

    protected Command passToNext(List<String> tokens) {
        if (next != null) {
            return next.handle(tokens);
        }
        throw new UnknownCommandException("Command \"" + tokens.get(0) + "\" not found. Type 'help' for a list of commands.");
    }

    protected static int parseInt(String value, String fieldName) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new InvalidCommandArgumentsException("Expected integer for " + fieldName + ", got: " + value, e);
        }
    }

    protected static String lower(String token) {
        return token.toLowerCase(Locale.ROOT);
    }
}
