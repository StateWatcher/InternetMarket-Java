package com.github.statewatcher.logging.logger;

import com.github.statewatcher.logging.ILogFormatter;
import com.github.statewatcher.logging.ILogger;
import com.github.statewatcher.logging.LogEvent;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

public class FileLogger implements ILogger {
    private final Path path;
    private ILogFormatter formatter;
    private final BufferedWriter writer;
    private boolean closed;

    public FileLogger(Path path, ILogFormatter formatter) {
        this.path = Objects.requireNonNull(path, "Path must not be null");
        this.formatter = Objects.requireNonNull(formatter, "Formatter must not be null");
        Path parent = this.path.getParent();
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            this.writer = Files.newBufferedWriter(this.path,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to open log file: " + path, e);
        }

    }

    @Override
    public void setFormatter(ILogFormatter formatter) {
        this.formatter = Objects.requireNonNull(formatter, "Formatter must not be null");
    }

    @Override
    public void log(LogEvent event) {
        if (closed) {
            throw new IllegalStateException("FileLogger is closed");
        }
        Objects.requireNonNull(event, "Log event must not be null");
        Objects.requireNonNull(formatter, "Formatter must not be null");
        try {
            writer.write(formatter.format(event));
            writer.newLine();
            writer.flush();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write log entry to: " + path, e);
        }
    }

    @Override
    public void close() {
        if (closed) {
            return;
        }
        try {
            writer.close();
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to close log file: " + path, e);
        } finally {
            closed = true;
        }
    }

    public boolean isClosed() {
        return closed;
    }
}
