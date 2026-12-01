package com.github.statewatcher.shop.chain;

public class UnknownCommandException extends IllegalArgumentException {
    public UnknownCommandException(String message) {
        super(message);
    }
}
