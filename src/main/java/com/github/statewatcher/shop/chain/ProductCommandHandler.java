package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.AddProductCommand;
import com.github.statewatcher.shop.command.ChangePriceCommand;
import com.github.statewatcher.shop.command.ChangeQuantityCommand;
import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.command.RemoveProductCommand;
import com.github.statewatcher.shop.command.TransferProductCommand;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.math.BigDecimal;
import java.util.List;

public class ProductCommandHandler extends CommandHandler {
    public ProductCommandHandler(ShopFacade facade) {
        super(facade);
    }

    @Override
    public Command handle(List<String> tokens) {
        return switch (lower(tokens.get(0))) {
            case "add" -> parseAdd(tokens);
            case "price" -> parsePrice(tokens);
            case "qty" -> parseQuantity(tokens);
            case "transfer" -> parseTransfer(tokens);
            case "remove" -> parseRemove(tokens);
            default -> passToNext(tokens);
        };
    }

    private Command parseAdd(List<String> tokens) {
        if (tokens.size() != 6) {
            throw new InvalidCommandArgumentsException("Usage: add <type> <name> <price> <weight> <qty>");
        }
        String type = lower(tokens.get(1));
        String name = tokens.get(2);
        if (name.isBlank()) {
            throw new InvalidCommandArgumentsException("Product name must not be blank");
        }
        BigDecimal price = parseMoney(tokens.get(3));
        double weight = parseWeight(tokens.get(4));
        int quantity = parseInt(tokens.get(5), "quantity");
        return new AddProductCommand(facade, type, name, price, weight, quantity);
    }

    private Command parsePrice(List<String> tokens) {
        if (tokens.size() != 3) {
            throw new InvalidCommandArgumentsException("Usage: price <id> <price>");
        }
        int productId = parseInt(tokens.get(1), "id");
        BigDecimal newPrice = parseMoney(tokens.get(2));
        return new ChangePriceCommand(facade, productId, newPrice);
    }

    private Command parseQuantity(List<String> tokens) {
        if (tokens.size() != 3) {
            throw new InvalidCommandArgumentsException("Usage: qty <id> <delta>");
        }
        int productId = parseInt(tokens.get(1), "id");
        int delta = parseInt(tokens.get(2), "delta");
        return new ChangeQuantityCommand(facade, productId, delta);
    }

    private Command parseTransfer(List<String> tokens) {
        if (tokens.size() != 4 && tokens.size() != 5) {
            throw new InvalidCommandArgumentsException("Usage: transfer <id> <from> <to> [qty]");
        }
        int productId = parseInt(tokens.get(1), "id");
        String from = lower(tokens.get(2));
        String to = lower(tokens.get(3));
        Integer quantity = (tokens.size() == 5) ? parseInt(tokens.get(4), "quantity") : null;
        return new TransferProductCommand(facade, productId, from, to, quantity);
    }

    private Command parseRemove(List<String> tokens) {
        if (tokens.size() != 2) {
            throw new InvalidCommandArgumentsException("Usage: remove <id>");
        }
        int productId = parseInt(tokens.get(1), "id");
        return new RemoveProductCommand(facade, productId);
    }

    private static BigDecimal parseMoney(String value) {
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new InvalidCommandArgumentsException("Expected price in rubles, got: " + value, e);
        }
    }

    private static double parseWeight(String value) {
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            throw new InvalidCommandArgumentsException("Expected weight in kg, got: " + value, e);
        }
    }
}
