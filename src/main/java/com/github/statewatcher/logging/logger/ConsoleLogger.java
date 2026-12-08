package com.github.statewatcher.logging.logger;

import com.github.statewatcher.logging.ILogFormatter;
import com.github.statewatcher.logging.ILogger;
import com.github.statewatcher.logging.LogEvent;

import java.util.Objects;

public class ConsoleLogger implements ILogger {
    private ILogFormatter formatter;

    public ConsoleLogger(ILogFormatter formatter) {
        this.formatter = Objects.requireNonNull(formatter, "Formatter must not be null");
    }

    @Override
    public void log(LogEvent event) {
        Objects.requireNonNull(event, "Log event must not be null");
        Objects.requireNonNull(formatter, "Formatter must not be null");
        System.out.println(formatter.format(event));
    }

    @Override
    public void setFormatter(ILogFormatter formatter) {
        this.formatter = Objects.requireNonNull(formatter, "Formatter must not be null");
    }
}
