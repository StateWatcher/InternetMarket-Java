package com.github.statewatcher.logging.formatter;

import com.github.statewatcher.logging.ILogFormatter;

import java.util.Locale;
import java.util.Objects;

public final class FormatterFactory {
    private FormatterFactory() {
    }

    public static ILogFormatter createFormatter(String type) {
        Objects.requireNonNull(type, "Formatter type must not be null");
        return switch (type.trim().toLowerCase(Locale.ROOT)) {
            case "text" -> new TextFormatter();
            case "json" -> new JsonFormatter();
            case "csv" -> new CsvFormatter();
            default ->
                    throw new IllegalArgumentException("Unknown formatter type " + type + ", available: text, json, csv");
        };
    }
}
