package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.CancelOrderCommand;
import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.command.ConfirmPaymentCommand;
import com.github.statewatcher.shop.command.CreateOrderCommand;
import com.github.statewatcher.shop.command.DeliverOrderCommand;
import com.github.statewatcher.shop.command.ShipOrderCommand;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class OrderCommandHandler extends CommandHandler {
    public OrderCommandHandler(ShopFacade facade) {
        super(facade);
    }

    @Override
    public Command handle(List<String> tokens) {
        return switch (lower(tokens.get(0))) {
            case "order" -> parseOrder(tokens);
            case "pay" -> new ConfirmPaymentCommand(facade, parseOrderId(tokens, "pay"));
            case "ship" -> new ShipOrderCommand(facade, parseOrderId(tokens, "ship"));
            case "deliver" -> new DeliverOrderCommand(facade, parseOrderId(tokens, "deliver"));
            case "cancel" -> new CancelOrderCommand(facade, parseOrderId(tokens, "cancel"));
            default -> passToNext(tokens);
        };
    }

    private Command parseOrder(List<String> tokens) {
        if (tokens.size() != 4 && tokens.size() != 5) {
            throw new InvalidCommandArgumentsException("Usage: order <customer> <id:qty,...> <delivery> [discounts]");
        }
        String customer = tokens.get(1);
        if (customer.isBlank()) {
            throw new InvalidCommandArgumentsException("Customer name must not be blank");
        }
        Map<Integer, Integer> items = parseItems(tokens.get(2));
        String delivery = lower(tokens.get(3));
        List<String> discounts = (tokens.size() == 5) ? parseDiscounts(tokens.get(4)) : List.of();
        return new CreateOrderCommand(facade, customer, items, delivery, discounts);
    }

    private Map<Integer, Integer> parseItems(String spec) {
        Map<Integer, Integer> result = new LinkedHashMap<>();
        for (String entry : spec.split(",", -1)) {
            String[] parts = entry.split(":", -1);
            if (parts.length != 2) {
                throw new InvalidCommandArgumentsException("Invalid item \"" + entry + "\", expected <id>:<qty>");
            }
            int productId = parseInt(parts[0].trim(), "id");
            int quantity = parseInt(parts[1].trim(), "quantity");
            if (quantity <= 0) {
                throw new InvalidCommandArgumentsException("Item quantity must be positive: " + entry);
            }
            result.merge(productId, quantity, Integer::sum);
        }
        return result;
    }

    private List<String> parseDiscounts(String spec) {
        List<String> discounts = new ArrayList<>();
        for (String part : spec.split(",", -1)) {
            String name = part.trim();
            if (name.isEmpty()) {
                throw new InvalidCommandArgumentsException("Empty discount name in: " + spec);
            }
            discounts.add(name);
        }
        return discounts;
    }

    private int parseOrderId(List<String> tokens, String commandName) {
        if (tokens.size() != 2) {
            throw new InvalidCommandArgumentsException("Usage: " + commandName + " <id>");
        }
        return parseInt(tokens.get(1), "id");
    }
}
