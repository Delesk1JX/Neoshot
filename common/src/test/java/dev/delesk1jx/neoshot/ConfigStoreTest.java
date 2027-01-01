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
        assertTrue(loaded.copyToClipboard);
        assertEquals(NeoshotConfig.DEFAULT_JPEG_QUALITY, loaded.jpegQuality);
        assertEquals(NeoshotConfig.DEFAULT_COUNTDOWN_SECONDS, loaded.countdownSeconds);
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
        config.copyToClipboard = false;
        config.disableGuiScaling = true;
        config.showSaveIndicator = false;
        config.resolutionMode = ResolutionMode.ULTRAWIDE;
        config.aspectRatio = AspectRatioMode.RATIO_4_3;
        config.windowScale = 4;
        config.delayFrames = 12;
        config.countdownSeconds = 7;
        config.jpegQuality = 72;
        config.format = FileFormat.JPG;
        store.save(config);

        NeoshotConfig loaded = store.load(message -> {
        });
        assertEquals("view_%world%", loaded.filenamePattern);
        assertEquals(true, loaded.overrideScreenshotKey);
        assertEquals(true, loaded.hideHud);
        assertEquals(false, loaded.saveFile);
        assertEquals(false, loaded.copyToClipboard);
        assertEquals(true, loaded.disableGuiScaling);
        assertEquals(false, loaded.showSaveIndicator);
        assertEquals(ResolutionMode.ULTRAWIDE, loaded.resolutionMode);
        assertEquals(AspectRatioMode.RATIO_4_3, loaded.aspectRatio);
        assertEquals(4, loaded.windowScale);
        assertEquals(12, loaded.delayFrames);
        assertEquals(7, loaded.countdownSeconds);
        assertEquals(72, loaded.jpegQuality);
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
    void keepsOlderBrokenBackups(@TempDir Path directory) throws Exception {
        ConfigStore store = new ConfigStore(directory);
        Files.writeString(directory.resolve("neoshot.json.broken"), "older backup");
        Files.writeString(store.file(), "{ this is not json");

        store.load(message -> {
        });

        assertEquals("older backup", Files.readString(directory.resolve("neoshot.json.broken")));
        assertEquals("{ this is not json", Files.readString(directory.resolve("neoshot.json.broken.2")));
    }

    @Test
    void oldConfigGetsDefaultsForNewFields(@TempDir Path directory) throws Exception {
        ConfigStore store = new ConfigStore(directory);
        Files.writeString(store.file(), "{\"filenamePattern\":\"old_%time%\",\"width\":1920,\"height\":1080}");

        NeoshotConfig loaded = store.load(message -> {
        });

        assertEquals("old_%time%", loaded.filenamePattern);
        assertEquals(1920, loaded.width);
        assertEquals(1080, loaded.height);
        assertTrue(loaded.copyToClipboard);
        assertTrue(loaded.showSaveIndicator);
        assertEquals(AspectRatioMode.OFF, loaded.aspectRatio);
        assertEquals(NeoshotConfig.DEFAULT_COUNTDOWN_SECONDS, loaded.countdownSeconds);
        assertEquals(NeoshotConfig.DEFAULT_JPEG_QUALITY, loaded.jpegQuality);
    }

    @Test
    void normalizesOutOfRangeNumbers(@TempDir Path directory) throws Exception {
        ConfigStore store = new ConfigStore(directory);
        Files.writeString(store.file(), "{\"width\":0,\"height\":-5,\"delayFrames\":1,\"windowScale\":99,"
                + "\"countdownSeconds\":500,\"jpegQuality\":0}");

        NeoshotConfig loaded = store.load(message -> {
        });

        assertEquals(1, loaded.width);
        assertEquals(1, loaded.height);
        assertEquals(NeoshotConfig.MIN_DELAY_FRAMES, loaded.delayFrames);
        assertEquals(NeoshotConfig.MAX_WINDOW_SCALE, loaded.windowScale);
        assertEquals(NeoshotConfig.MAX_COUNTDOWN_SECONDS, loaded.countdownSeconds);
        assertEquals(NeoshotConfig.MIN_JPEG_QUALITY, loaded.jpegQuality);
    }

    @Test
    void writeFailureDoesNotBackUpValidConfig(@TempDir Path directory) throws Exception {
        ConfigStore store = new ConfigStore(directory);
        Files.writeString(store.file(), "{\"width\":0,\"height\":0}");
        Files.createDirectory(directory.resolve("neoshot.json.tmp"));
        List<String> warnings = new ArrayList<>();

        NeoshotConfig loaded = store.load(warnings::add);

        assertEquals(1, loaded.width);
        assertEquals(1, loaded.height);
        assertTrue(Files.exists(store.file()));
        assertFalse(Files.exists(directory.resolve("neoshot.json.broken")));
        assertFalse(warnings.isEmpty());
        assertEquals("{\"width\":0,\"height\":0}", Files.readString(store.file()));
    }
}
