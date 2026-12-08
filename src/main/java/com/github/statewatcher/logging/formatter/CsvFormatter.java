package com.github.statewatcher.logging.formatter;

import com.github.statewatcher.logging.ILogFormatter;
import com.github.statewatcher.logging.LogEvent;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class CsvFormatter implements ILogFormatter {
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC);

    @Override
    public String format(LogEvent event) {
        Objects.requireNonNull(event, "Log event must not be null");
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append(TIME_FORMATTER.format(event.timestamp()))
                .append(';').append(event.level().name()).append(';')
                .append(sanitize(event.source().name())).append(';')
                .append(sanitize(event.message()));
        return stringBuilder.toString();
    }

    private static String sanitize(String value) {
        return value.replace(';', ' ')
                .replace('\r', ' ')
                .replace('\n', ' ');
    }
}
