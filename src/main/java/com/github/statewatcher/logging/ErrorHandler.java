package com.github.statewatcher.logging;

import java.util.Objects;

public class ErrorHandler {
    private final ILogger logger;

    public ErrorHandler(ILogger logger) {
        this.logger = Objects.requireNonNull(logger, "Logger must not be null");
    }

    public void reportError(String message) {
        Objects.requireNonNull(message, "Error message must not be null");
        logger.log(new LogEvent(LogLevel.ERROR, LogSource.ERROR, message));
    }

    public void reportError(String context, Throwable error) {
        Objects.requireNonNull(error, "Error must not be null");
        String details = error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName();
        String message = (context == null || context.isBlank()) ? details : context + " -> " + details;
        logger.log(new LogEvent(LogLevel.ERROR, LogSource.ERROR, message));
    }
}

