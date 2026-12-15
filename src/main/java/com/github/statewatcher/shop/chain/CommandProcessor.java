package com.github.statewatcher.shop.chain;

import com.github.statewatcher.logging.LogEvent;
import com.github.statewatcher.logging.LogLevel;
import com.github.statewatcher.logging.LogSource;
import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.command.SetFormatCommand;
import com.github.statewatcher.shop.command.SetLoggerCommand;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class CommandProcessor {
    private final ShopFacade facade;
    private final CommandHandler chainHead;

    public CommandProcessor(ShopFacade facade) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        CommandHandler productHandler = new ProductCommandHandler(facade);
        CommandHandler orderHandler = new OrderCommandHandler(facade);
        CommandHandler infoHandler = new InfoCommandHandler(facade);
        CommandHandler logHandler = new LogCommandHandler(facade);
        CommandHandler saveHandler = new SaveShopHandler(facade);
        CommandHandler loadHandler = new LoadShopHandler(facade);
        CommandHandler discountHandler = new DiscountCommandHandler(facade);
        CommandHandler settingsHandler = new SettingsCommandHandler(facade);
        productHandler.setNext(orderHandler)
                .setNext(infoHandler)
                .setNext(logHandler)
                .setNext(saveHandler)
                .setNext(loadHandler)
                .setNext(discountHandler)
                .setNext(settingsHandler);
        this.chainHead = productHandler;
    }

    public Command parse(String inputLine) {
        List<String> tokens = splitTokens(inputLine);
        if (tokens.isEmpty()) {
            throw new InvalidCommandArgumentsException("Empty input. Type 'help' for a list of commands.");
        }
        return chainHead.handle(tokens);
    }

    public String process(String inputLine) {
        try {
            Command command = parse(inputLine);
            if (!(command instanceof SetLoggerCommand) && !(command instanceof SetFormatCommand)) {
                facade.getLoggingProxy().log(new LogEvent(LogLevel.INFO, LogSource.USER, inputLine.trim()));
            }
            return facade.executeCommand(command);
        } catch (RuntimeException e) {
            facade.getErrorHandler().reportError(inputLine, e);
            throw e;
        }
    }

    private static List<String> splitTokens(String input) {
        if (input == null) {
            return List.of();
        }
        List<String> tokens = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            if (ch == '"') {
                inQuotes = !inQuotes;
            } else if (Character.isWhitespace(ch) && !inQuotes) {
                if (!current.isEmpty()) {
                    tokens.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(ch);
            }
        }
        if (inQuotes) {
            throw new InvalidCommandArgumentsException("Unclosed quote in input: " + input);
        }
        if (!current.isEmpty()) {
            tokens.add(current.toString());
        }
        return tokens;
    }
}
