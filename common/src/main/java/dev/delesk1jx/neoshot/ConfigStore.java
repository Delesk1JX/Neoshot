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
        if (!Files.exists(file)) {
            NeoshotConfig defaults = NeoshotConfig.defaults();
            try {
                save(defaults);
            } catch (IOException saveException) {
                warningSink.accept("Could not write default configuration: " + saveException.getMessage());
            }
            return defaults;
        }

        String json;
        try {
            json = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException readException) {
            warningSink.accept("Could not read " + file.getFileName() + " (" + readException.getMessage() + "); using defaults");
            return NeoshotConfig.defaults();
        }

        NeoshotConfig parsed;
        try {
            parsed = GSON.fromJson(json, NeoshotConfig.class);
            if (parsed == null) {
                throw new JsonParseException("Configuration is empty");
            }
        } catch (RuntimeException parseException) {
            warningSink.accept("Could not parse " + file.getFileName() + " (" + parseException.getMessage() + "); using defaults");
            backupBrokenConfig(warningSink);
            NeoshotConfig defaults = NeoshotConfig.defaults();
            try {
                save(defaults);
            } catch (IOException saveException) {
                warningSink.accept("Could not write default configuration: " + saveException.getMessage());
            }
            return defaults;
        }

        NeoshotConfig normalized = parsed.normalized();
        if (!GSON.toJson(normalized).equals(GSON.toJson(parsed))) {
            try {
                save(normalized);
            } catch (IOException saveException) {
                warningSink.accept("Could not rewrite normalized " + file.getFileName() + " (" + saveException.getMessage() + "); keeping loaded values");
            }
        }
        return normalized;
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

    private void backupBrokenConfig(Consumer<String> warningSink) {
        if (!Files.exists(file)) {
            return;
        }
        try {
            Path backup = file.resolveSibling(file.getFileName() + ".broken");
            int suffix = 2;
            while (Files.exists(backup)) {
                backup = file.resolveSibling(file.getFileName() + ".broken." + suffix);
                suffix++;
            }
            Files.move(file, backup);
        } catch (IOException exception) {
            warningSink.accept("Could not back up broken configuration: " + exception.getMessage());
        }
    }
}
