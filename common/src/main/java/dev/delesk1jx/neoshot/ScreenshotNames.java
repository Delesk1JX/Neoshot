package dev.delesk1jx.neoshot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Set;

/** Builds safe, unique screenshot file names. */
public final class ScreenshotNames {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final int MAX_PREFIX_BYTES = 180;
    private static final Set<String> WINDOWS_RESERVED = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9");

    private ScreenshotNames() {
    }

    public static String timestamp(LocalDateTime now) {
        return TIMESTAMP.format(now);
    }

    public static String date(LocalDateTime now) {
        return DATE.format(now);
    }

    public static String counter(int value) {
        return String.format(Locale.ROOT, "%05d", Math.max(0, value));
    }

    public static String expand(String pattern, String timestamp, String worldName) {
        return expand(pattern, timestamp, worldName, 0, 0, null);
    }

    public static String expand(String pattern, String timestamp, String worldName,
                                int width, int height, FileFormat format) {
        String date = timestamp != null && timestamp.length() >= 10 ? timestamp.substring(0, 10) : "";
        return expand(pattern, new ScreenshotContext(timestamp, date, worldName, "", "", "", ""),
                width, height, format);
    }

    public static String expand(String pattern, ScreenshotContext context,
                                int width, int height, FileFormat format) {
        ScreenshotContext values = context == null
                ? new ScreenshotContext("", "", "", "", "", "", "")
                : context;
        String value = pattern == null ? "" : pattern;
        value = value.replace("%time%", values.timestamp());
        value = value.replace("%date%", values.date());
        value = value.replace("%world%", values.world());
        value = value.replace("%dimension%", values.dimension());
        value = value.replace("%biome%", values.biome());
        value = value.replace("%player%", values.player());
        value = value.replace("%counter%", values.counter());
        if (width > 0) {
            value = value.replace("%width%", Integer.toString(width));
        }
        if (height > 0) {
            value = value.replace("%height%", Integer.toString(height));
        }
        if (format != null) {
            value = value.replace("%format%", format.name().toLowerCase(Locale.ROOT));
        }
        return sanitize(value);
    }

    public static String sanitize(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int offset = 0; offset < value.length(); ) {
            int codePoint = value.codePointAt(offset);
            offset += Character.charCount(codePoint);
            if (codePoint < 0x20 || codePoint == 0x7f || "\\/:*?\"<>|".indexOf(codePoint) >= 0) {
                builder.append('_');
            } else {
                builder.appendCodePoint(codePoint);
            }
        }

        String result = trimTrailingDotsAndSpaces(builder.toString());
        if (result.isEmpty()) {
            result = "neoshot";
        }
        result = truncateToUtf8Bytes(result, MAX_PREFIX_BYTES);
        result = trimTrailingDotsAndSpaces(result);
        if (result.isEmpty()) {
            result = "neoshot";
        }
        if (isWindowsReserved(result)) {
            result = "_" + result;
            result = truncateToUtf8Bytes(result, MAX_PREFIX_BYTES);
        }
        return result;
    }

    private static String trimTrailingDotsAndSpaces(String value) {
        int end = value.length();
        while (end > 0) {
            char c = value.charAt(end - 1);
            if (c != '.' && c != ' ') {
                break;
            }
            end--;
        }
        return value.substring(0, end);
    }

    private static String truncateToUtf8Bytes(String value, int maxBytes) {
        if (value.getBytes(StandardCharsets.UTF_8).length <= maxBytes) {
            return value;
        }
        StringBuilder builder = new StringBuilder();
        int bytes = 0;
        for (int offset = 0; offset < value.length(); ) {
            int codePoint = value.codePointAt(offset);
            offset += Character.charCount(codePoint);
            String part = new String(Character.toChars(codePoint));
            int partBytes = part.getBytes(StandardCharsets.UTF_8).length;
            if (bytes + partBytes > maxBytes) {
                break;
            }
            builder.append(part);
            bytes += partBytes;
        }
        return builder.toString();
    }

    private static boolean isWindowsReserved(String value) {
        return WINDOWS_RESERVED.contains(value.toUpperCase(Locale.ROOT));
    }

    /**
     * Atomically reserves a fresh file name by creating an empty placeholder file.
     * The caller writes the image to this path or deletes the placeholder if capturing fails.
     */
    public static Path reservePath(Path directory, String prefix, FileFormat format) throws IOException {
        String extension = format.extension();
        for (int suffix = 1; ; suffix++) {
            String name = suffix == 1 ? prefix : prefix + "_" + suffix;
            Path candidate = directory.resolve(name + extension);
            try {
                return Files.createFile(candidate);
            } catch (FileAlreadyExistsException ignored) {
                // Try the next suffix.
            }
        }
    }
}
