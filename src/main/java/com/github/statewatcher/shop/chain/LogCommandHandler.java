package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.command.SetFormatCommand;
import com.github.statewatcher.shop.command.SetLoggerCommand;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.List;

public class LogCommandHandler extends CommandHandler {
    public LogCommandHandler(ShopFacade facade) {
        super(facade);
    }

    @Override
    public Command handle(List<String> tokens) {
        String cmd = lower(tokens.get(0));
        return switch (cmd) {
            case "set_logger" -> parseSetLogger(tokens);
            case "set_format" -> parseSetFormat(tokens);
            default -> passToNext(tokens);
        };
    }

    private Command parseSetLogger(List<String> tokens) {
        if (tokens.size() < 2 || tokens.size() > 3) {
            throw new InvalidCommandArgumentsException("Usage: set_logger <console|null> or set_logger file <path>");
        }
        String type = lower(tokens.get(1));
        if ("file".equals(type)) {
            if (tokens.size() != 3) {
                throw new InvalidCommandArgumentsException("Usage: set_logger file <path>");
            }
            return new SetLoggerCommand(facade, type, tokens.get(2));
        }
        if (tokens.size() != 2) {
            throw new InvalidCommandArgumentsException("Logger '" + type + "' does not take a file path");
        }
        return new SetLoggerCommand(facade, type, null);
    }

    private Command parseSetFormat(List<String> tokens) {
        if (tokens.size() != 2) {
            throw new InvalidCommandArgumentsException("Usage: set_format <text|json|csv>");
        }
        return new SetFormatCommand(facade, lower(tokens.get(1)));
    }
}
