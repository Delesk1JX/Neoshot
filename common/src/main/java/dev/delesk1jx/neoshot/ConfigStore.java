package dev.delesk1jx.neoshot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.function.Consumer;

/** Reads and writes {@code config/neoshot.json}. */
public final class ConfigStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final Path file;

    public ConfigStore(Path configDirectory) {
        this.file = configDirectory.resolve("neoshot.json");
    }

    public Path file() {
        return file;
    }

    public NeoshotConfig load(Consumer<String> warningSink) {
        try {
            if (!Files.exists(file)) {
                NeoshotConfig defaults = NeoshotConfig.defaults();
                save(defaults);
                return defaults;
            }

            String json = Files.readString(file, StandardCharsets.UTF_8);
            NeoshotConfig parsed = GSON.fromJson(json, NeoshotConfig.class);
            if (parsed == null) {
                throw new JsonParseException("Configuration is empty");
            }
            NeoshotConfig normalized = parsed.normalized();
            if (!GSON.toJson(normalized).equals(GSON.toJson(parsed))) {
                save(normalized);
            }
            return normalized;
        } catch (Exception exception) {
            warningSink.accept("Could not read " + file.getFileName() + " (" + exception.getMessage() + "); using defaults");
            backupBrokenConfig();
            NeoshotConfig defaults = NeoshotConfig.defaults();
            try {
                save(defaults);
            } catch (IOException saveException) {
                warningSink.accept("Could not write default configuration: " + saveException.getMessage());
            }
            return defaults;
        }
    }

    public void save(NeoshotConfig config) throws IOException {
        NeoshotConfig normalized = config.normalized();
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }

        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temporary, GSON.toJson(normalized) + System.lineSeparator(), StandardCharsets.UTF_8);
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void backupBrokenConfig() {
        if (!Files.exists(file)) {
            return;
        }
        try {
            Path backup = file.resolveSibling(file.getFileName() + ".broken");
            Files.move(file, backup, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ignored) {
            // The defaults are still written; losing the backup is preferable to blocking startup.
        }
    }
}
