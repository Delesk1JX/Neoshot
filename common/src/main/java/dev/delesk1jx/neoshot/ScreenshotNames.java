package dev.delesk1jx.neoshot;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Builds safe, unique screenshot file names. */
public final class ScreenshotNames {
    private static final DateTimeFormatter TIMESTAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss");
    private static final int MAX_PREFIX_LENGTH = 120;

    private ScreenshotNames() {
    }

    public static String timestamp(LocalDateTime now) {
        return TIMESTAMP.format(now);
    }

    public static String expand(String pattern, String timestamp, String worldName) {
        String value = pattern == null ? "" : pattern;
        value = value.replace("%time%", timestamp == null ? "" : timestamp);
        value = value.replace("%world%", worldName == null ? "" : worldName);
        return sanitize(value);
    }

    public static String sanitize(String value) {
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c < 0x20 || c == 0x7f || "\\/:*?\"<>|".indexOf(c) >= 0) {
                builder.append('_');
            } else {
                builder.append(c);
            }
        }

        String result = builder.toString().replaceAll("[. ]+$", "");
        if (result.isEmpty()) {
            result = "neoshot";
        }
        if (result.length() > MAX_PREFIX_LENGTH) {
            result = result.substring(0, MAX_PREFIX_LENGTH).replaceAll("[. ]+$", "");
        }
        return result;
    }

    public static Path uniquePath(Path directory, String prefix, FileFormat format) throws IOException {
        String extension = format.extension();
        Path candidate = directory.resolve(prefix + extension);
        int suffix = 2;
        while (Files.exists(candidate)) {
            candidate = directory.resolve(prefix + "_" + suffix + extension);
            suffix++;
        }
        return candidate;
    }
}
