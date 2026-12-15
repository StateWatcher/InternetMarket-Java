package com.github.statewatcher.serialization;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

public class ShopLoader {
    public ShopMemento load(String filename) {
        Objects.requireNonNull(filename, "Filename must not be null");
        if (filename.isBlank()) {
            throw new IllegalArgumentException("Load filename must not be blank");
        }
        if (!FileValidator.validate(filename)) {
            throw new IllegalArgumentException(FileValidator.diagnoseFailure(filename));
        }

        Path path = Path.of(filename);
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            if (!FileValidator.validateSignature(reader)) {
                throw new IllegalArgumentException("Invalid save file signature: " + filename);
            }
            Integer version = FileValidator.parseVersionHeader(reader.readLine());
            if (version == null || version != FileValidator.CURRENT_VERSION) {
                throw new IllegalArgumentException("Invalid or unsupported save file version: " + filename);
            }
            String checksum = FileValidator.parseChecksumHeader(reader.readLine());
            if (checksum == null) {
                throw new IllegalArgumentException("Invalid save file checksum header: " + filename);
            }
            String jsonBody = FileValidator.readRemaining(reader);
            if (jsonBody.isEmpty()) {
                throw new IllegalArgumentException("Save file body is empty: " + filename);
            }
            String actualChecksum = FileValidator.computeChecksum(jsonBody);
            if (!checksum.equalsIgnoreCase(actualChecksum)) {
                throw new IllegalArgumentException("Save file checksum mismatch: " + filename);
            }
            return MementoSerializer.deserializeMemento(jsonBody, version, checksum);
        } catch (MalformedInputException e) {
            throw new IllegalArgumentException("Save file is corrupted (invalid UTF-8 encoding): " + filename, e);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to load shop state from file: " + filename, e);
        }
    }
}
