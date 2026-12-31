package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConfigStoreTest {
    @Test
    void createsDefaultsOnFirstLoad(@TempDir Path directory) {
        ConfigStore store = new ConfigStore(directory);
        NeoshotConfig loaded = store.load(message -> {
        });

        assertEquals(NeoshotConfig.DEFAULT_FILENAME_PATTERN, loaded.filenamePattern);
        assertEquals(3840, loaded.width);
        assertEquals(2160, loaded.height);
        assertEquals(FileFormat.PNG, loaded.format);
        assertTrue(Files.exists(store.file()));
    }

    @Test
    void roundTripsAllFields(@TempDir Path directory) throws Exception {
        ConfigStore store = new ConfigStore(directory);
        NeoshotConfig config = NeoshotConfig.defaults();
        config.filenamePattern = "view_%world%";
        config.overrideScreenshotKey = true;
        config.hideHud = true;
        config.saveFile = false;
        config.disableGuiScaling = true;
        config.resolutionMode = ResolutionMode.WINDOW_SCALE;
        config.windowScale = 4;
        config.delayFrames = 12;
        config.format = FileFormat.JPG;
        store.save(config);

        NeoshotConfig loaded = store.load(message -> {
        });
        assertEquals("view_%world%", loaded.filenamePattern);
        assertEquals(true, loaded.overrideScreenshotKey);
        assertEquals(true, loaded.hideHud);
        assertEquals(false, loaded.saveFile);
        assertEquals(true, loaded.disableGuiScaling);
        assertEquals(ResolutionMode.WINDOW_SCALE, loaded.resolutionMode);
        assertEquals(4, loaded.windowScale);
        assertEquals(12, loaded.delayFrames);
        assertEquals(FileFormat.JPG, loaded.format);
    }

    @Test
    void backsUpBrokenFileAndUsesDefaults(@TempDir Path directory) throws Exception {
        ConfigStore store = new ConfigStore(directory);
        Files.writeString(store.file(), "{ this is not json");
        List<String> warnings = new ArrayList<>();

        NeoshotConfig loaded = store.load(warnings::add);

        assertEquals(NeoshotConfig.DEFAULT_FILENAME_PATTERN, loaded.filenamePattern);
        assertFalse(warnings.isEmpty());
        assertTrue(Files.exists(directory.resolve("neoshot.json.broken")));
    }

    @Test
    void normalizesOutOfRangeNumbers(@TempDir Path directory) throws Exception {
        ConfigStore store = new ConfigStore(directory);
        Files.writeString(store.file(), "{\"width\":0,\"height\":-5,\"delayFrames\":1,\"windowScale\":99}");

        NeoshotConfig loaded = store.load(message -> {
        });

        assertEquals(1, loaded.width);
        assertEquals(1, loaded.height);
        assertEquals(NeoshotConfig.MIN_DELAY_FRAMES, loaded.delayFrames);
        assertEquals(NeoshotConfig.MAX_WINDOW_SCALE, loaded.windowScale);
    }
}
