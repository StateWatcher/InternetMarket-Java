package com.github.statewatcher.logging.proxy;

import com.github.statewatcher.logging.ILogFormatter;
import com.github.statewatcher.logging.ILogger;
import com.github.statewatcher.logging.LogEvent;
import com.github.statewatcher.logging.formatter.FormatterFactory;
import com.github.statewatcher.logging.formatter.TextFormatter;
import com.github.statewatcher.logging.logger.ConsoleLogger;
import com.github.statewatcher.logging.logger.FileLogger;
import com.github.statewatcher.logging.logger.NullLogger;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;

public class LoggingProxy implements ILogger {
    private ILogger currentLogger;
    private ILogFormatter currentFormatter;

    public LoggingProxy() {
        this(new TextFormatter());
    }

    private LoggingProxy(ILogFormatter defaultFormatter) {
        this(new ConsoleLogger(defaultFormatter), defaultFormatter);
    }

    public LoggingProxy(ILogger logger, ILogFormatter formatter) {
        this.currentLogger = Objects.requireNonNull(logger, "Logger must not be null");
        this.currentFormatter = Objects.requireNonNull(formatter, "Formatter must not be null");
        this.currentLogger.setFormatter(this.currentFormatter);
    }

    @Override
    public void log(LogEvent event) {
        Objects.requireNonNull(event, "Log event must not be null");
        currentLogger.log(event);
    }

    public void setLogger(ILogger newLogger) {
        Objects.requireNonNull(newLogger, "New logger must not be null");
        if (newLogger == currentLogger) {
            return;
        }
        ILogger oldLogger = currentLogger;
        newLogger.setFormatter(currentFormatter);
        currentLogger = newLogger;
        oldLogger.close();
    }

    @Override
    public void setFormatter(ILogFormatter newFormatter) {
        Objects.requireNonNull(newFormatter, "Formatter must not be null");
        if (newFormatter == currentFormatter) {
            return;
        }
        currentFormatter = newFormatter;
        currentLogger.setFormatter(newFormatter);
    }

    public void setLoggerFromString(String type) {
        setLoggerFromString(type, null);
    }

    public void setLoggerFromString(String type, String filePath) {
        Objects.requireNonNull(type, "Logger type must not be null");
        ILogger next = switch (type.trim().toLowerCase(Locale.ROOT)) {
            case "console" -> new ConsoleLogger(currentFormatter);
            case "null" -> new NullLogger();
            case "file" -> {
                if (filePath == null || filePath.isBlank()) {
                    throw new IllegalArgumentException("File path must be provided for file logger");
                }
                yield new FileLogger(Path.of(filePath), currentFormatter);
            }
            default -> throw new IllegalArgumentException(
                    "Unknown logger type \"" + type + "\", available: console, file, null");
        };
        setLogger(next);
    }

    public void setFormatterFromString(String type) {
        setFormatter(FormatterFactory.createFormatter(type));
    }

    public ILogger getCurrentLogger() {
        return currentLogger;
    }

    public ILogFormatter getCurrentFormatter() {
        return currentFormatter;
    }

    @Override
    public void close() {
        currentLogger.close();
    }
}
