package com.github.statewatcher.logging.formatter;

import com.github.statewatcher.logging.ILogFormatter;
import com.github.statewatcher.logging.LogEvent;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;

import java.time.temporal.ChronoUnit;
import java.util.Objects;

public class JsonFormatter implements ILogFormatter {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    @Override
    public String format(LogEvent event) {
        Objects.requireNonNull(event, "Log event must not be null");
        JsonObject json = new JsonObject();
        json.addProperty("timestamp", event.timestamp().truncatedTo(ChronoUnit.SECONDS).toString());
        json.addProperty("level", event.level().name());
        json.addProperty("source", event.source().name());
        json.addProperty("message", event.message());
        return GSON.toJson(json);
    }
}
