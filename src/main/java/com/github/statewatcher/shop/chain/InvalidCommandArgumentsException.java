package com.github.statewatcher.shop.chain;

public class InvalidCommandArgumentsException extends IllegalArgumentException {
    public InvalidCommandArgumentsException(String message) {
        super(message);
    }

    public InvalidCommandArgumentsException(String message, Throwable cause) {
        super(message, cause);
    }
}
