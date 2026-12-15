package com.github.statewatcher.serialization;

import com.github.statewatcher.shop.system.ShopSystem;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public class ShopSaver {
    public void save(ShopSystem system, String filename) {
        Objects.requireNonNull(system, "ShopSystem must not be null");
        Objects.requireNonNull(filename, "Filename must not be null");
        if (filename.isBlank()) {
            throw new IllegalArgumentException("Save filename must not be blank");
        }

        ShopMemento memento = system.createMemento();
        String jsonBody = MementoSerializer.serializeBody(memento);
        String checksum = FileValidator.computeChecksum(jsonBody);
        Path path = Path.of(filename);

        try {
            Path parent = path.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (BufferedWriter writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                writer.write(FileValidator.MAGIC_SIGNATURE);
                writer.write('\n');
                writer.write(FileValidator.VERSION_PREFIX + memento.getVersion());
                writer.write('\n');
                writer.write(FileValidator.CHECKSUM_PREFIX + checksum);
                writer.write('\n');
                writer.write(jsonBody);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to save shop state to file: " + filename, e);
        }
    }
}
