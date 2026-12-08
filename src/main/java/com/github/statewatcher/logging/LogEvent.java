package com.github.statewatcher.logging;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;

public record LogEvent(Instant timestamp, LogLevel level, LogSource source, String message) {
    public LogEvent {
        Objects.requireNonNull(timestamp, "Timestamp must not be null");
        Objects.requireNonNull(level, "Log level must not be null");
        Objects.requireNonNull(source, "Source must not be null");
        Objects.requireNonNull(message, "Message must not be null");
    }

    public LogEvent(LogLevel level, LogSource source, String message) {
        this(Instant.now(), level, source, message);
    }

    public static String getCurrentTimestamp() {
        return Instant.now().truncatedTo(ChronoUnit.SECONDS).toString();
    }
}
