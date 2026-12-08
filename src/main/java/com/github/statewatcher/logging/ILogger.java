package com.github.statewatcher.logging;

public interface ILogger extends AutoCloseable {
    void log(LogEvent event);

    void setFormatter(ILogFormatter formatter);

    @Override
    default void close() {
    }

}
