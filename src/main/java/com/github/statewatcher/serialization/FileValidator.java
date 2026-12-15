package com.github.statewatcher.serialization;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.MalformedInputException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.zip.CRC32;

public final class FileValidator {
    public static final String MAGIC_SIGNATURE = "SHOP_SAVE_V1";
    public static final int CURRENT_VERSION = 1;
    public static final String VERSION_PREFIX = "VERSION:";
    public static final String CHECKSUM_ALGORITHM = "CRC32";
    public static final String CHECKSUM_PREFIX = "CHECKSUM:" + CHECKSUM_ALGORITHM + ":";

    private FileValidator() {
    }

    public static boolean validate(String filename) {
        if (filename == null || filename.isBlank()) {
            return false;
        }
        Path path = Path.of(filename);
        if (!Files.isRegularFile(path)) {
            return false;
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return validateSignature(reader)
                    && validateVersion(reader)
                    && validateChecksum(reader);
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

    public static String diagnoseFailure(String filename) {
        if (filename == null || filename.isBlank()) {
            return "Save file path must not be blank";
        }
        Path path = Path.of(filename);
        if (!Files.exists(path)) {
            return "Save file does not exist: " + filename;
        }
        if (!Files.isRegularFile(path)) {
            return "Save path is not a regular file: " + filename;
        }
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            if (!validateSignature(reader)) {
                return "Invalid save file signature (expected " + MAGIC_SIGNATURE + "): " + filename;
            }
            if (!validateVersion(reader)) {
                return "Invalid or unsupported save file version (expected " + CURRENT_VERSION + "): " + filename;
            }
            if (!validateChecksum(reader)) {
                return "Save file checksum mismatch or corrupted header: " + filename;
            }
            return "Valid save file";
        } catch (MalformedInputException e) {
            return "Save file is corrupted (invalid UTF-8 encoding): " + filename;
        } catch (IOException e) {
            return "Failed to read save file (" + e.getMessage() + "): " + filename;
        }
    }

    public static boolean validateSignature(BufferedReader reader) throws IOException {
        Objects.requireNonNull(reader, "Reader must not be null");
        String line = reader.readLine();
        return MAGIC_SIGNATURE.equals(line);
    }

    public static boolean validateVersion(BufferedReader reader) throws IOException {
        Objects.requireNonNull(reader, "Reader must not be null");
        String line = reader.readLine();
        Integer version = parseVersionHeader(line);
        return version != null && version == CURRENT_VERSION;
    }

    public static boolean validateChecksum(BufferedReader reader) throws IOException {
        Objects.requireNonNull(reader, "Reader must not be null");
        String headerLine = reader.readLine();
        String expectedChecksum = parseChecksumHeader(headerLine);
        if (expectedChecksum == null) {
            return false;
        }
        String payload = readRemaining(reader);
        if (payload.isEmpty()) {
            return false;
        }
        String actualChecksum = computeChecksum(payload);
        return expectedChecksum.equalsIgnoreCase(actualChecksum);
    }

    public static String computeChecksum(String payload) {
        Objects.requireNonNull(payload, "Payload must not be null");
        return computeChecksum(payload.getBytes(StandardCharsets.UTF_8));
    }

    public static String computeChecksum(byte[] bytes) {
        Objects.requireNonNull(bytes, "Bytes must not be null");
        CRC32 crc = new CRC32();
        crc.update(bytes);
        return String.format(Locale.ROOT, "%08x", crc.getValue());
    }

    static Integer parseVersionHeader(String line) {
        if (line == null || !line.startsWith(VERSION_PREFIX)) {
            return null;
        }
        String raw = line.substring(VERSION_PREFIX.length()).trim();
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    static String parseChecksumHeader(String line) {
        if (line == null || !line.startsWith(CHECKSUM_PREFIX)) {
            return null;
        }
        String raw = line.substring(CHECKSUM_PREFIX.length()).trim();
        if (raw.length() != 8) {
            return null;
        }
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            boolean isHex = (ch >= '0' && ch <= '9')
                    || (ch >= 'a' && ch <= 'f')
                    || (ch >= 'A' && ch <= 'F');
            if (!isHex) {
                return null;
            }
        }
        return raw;
    }

    static String readRemaining(BufferedReader reader) throws IOException {
        Objects.requireNonNull(reader, "Reader must not be null");
        StringBuilder sb = new StringBuilder();
        char[] buffer = new char[4096];
        int read;
        while ((read = reader.read(buffer)) != -1) {
            sb.append(buffer, 0, read);
        }
        return sb.toString();
    }
}
