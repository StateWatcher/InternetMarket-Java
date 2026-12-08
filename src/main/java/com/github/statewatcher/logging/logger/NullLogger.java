package com.github.statewatcher.logging.logger;

import com.github.statewatcher.logging.ILogFormatter;
import com.github.statewatcher.logging.ILogger;
import com.github.statewatcher.logging.LogEvent;

public class NullLogger implements ILogger {
    @Override
    public void log(LogEvent event) {
        return;
    }

    @Override
    public void setFormatter(ILogFormatter formatter) {
        return;
    }
}
