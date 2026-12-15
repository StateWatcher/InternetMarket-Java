package com.github.statewatcher.shop.chain;

import com.github.statewatcher.shop.command.ActivateDiscountCommand;
import com.github.statewatcher.shop.command.Command;
import com.github.statewatcher.shop.command.DeactivateDiscountCommand;
import com.github.statewatcher.shop.facade.ShopFacade;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

public class DiscountCommandHandler extends CommandHandler {
    public DiscountCommandHandler(ShopFacade facade) {
        super(facade);
    }

    @Override
    public Command handle(List<String> tokens) {
        String cmd = lower(tokens.get(0));
        if ("activate_discount".equals(cmd)) {
            return parseActivate(tokens, 1);
        }
        if ("activate".equals(cmd) && tokens.size() >= 2 && "discount".equals(lower(tokens.get(1)))) {
            return parseActivate(tokens, 2);
        }
        if ("deactivate_discount".equals(cmd)) {
            return parseDeactivate(tokens, 1);
        }
        if ("deactivate".equals(cmd) && tokens.size() >= 2 && "discount".equals(lower(tokens.get(1)))) {
            return parseDeactivate(tokens, 2);
        }
        return passToNext(tokens);
    }

    private Command parseActivate(List<String> tokens, int typeIndex) {
        if (tokens.size() <= typeIndex) {
            throw new InvalidCommandArgumentsException(
                    "Usage: activate_discount <type> [rate] [validUntil]");
        }
        String type = lower(tokens.get(typeIndex));
        if (type.isBlank()) {
            throw new InvalidCommandArgumentsException("Discount type must not be blank");
        }
        int extraCount = tokens.size() - (typeIndex + 1);
        if (extraCount > 2) {
            throw new InvalidCommandArgumentsException(
                    "Usage: activate_discount <type> [rate] [validUntil]");
        }
        BigDecimal rate = null;
        Instant validUntil = null;
        if (extraCount == 1) {
            String arg = tokens.get(typeIndex + 1);
            try {
                rate = new BigDecimal(arg);
            } catch (NumberFormatException ignored) {
                validUntil = parseInstant(arg);
            }
        } else if (extraCount == 2) {
            String rateArg = tokens.get(typeIndex + 1);
            try {
                rate = new BigDecimal(rateArg);
            } catch (NumberFormatException e) {
                throw new InvalidCommandArgumentsException("Expected numeric discount rate, got: " + rateArg, e);
            }
            validUntil = parseInstant(tokens.get(typeIndex + 2));
        }
        return new ActivateDiscountCommand(facade, type, rate, validUntil);
    }

    private Command parseDeactivate(List<String> tokens, int typeIndex) {
        if (tokens.size() != typeIndex + 1 || tokens.get(typeIndex).isBlank()) {
            throw new InvalidCommandArgumentsException("Usage: deactivate_discount <type>");
        }
        return new DeactivateDiscountCommand(facade, lower(tokens.get(typeIndex)));
    }

    private static Instant parseInstant(String value) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            throw new InvalidCommandArgumentsException(
                    "Expected ISO-8601 timestamp for validUntil (e.g. 2027-12-31T23:59:59Z), got: " + value, e);
        }
    }
}
