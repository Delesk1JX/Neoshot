package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScreenshotNamesTest {
    @Test
    void expandsPattern() {
        assertEquals("neoshot_2026-12-31_12.00.00_My_World",
                ScreenshotNames.expand("neoshot_%time%_%world%", "2026-12-31_12.00.00", "My/World"));
    }

    @Test
    void removesPathSeparatorsAndReservedCharacters() {
        assertEquals("a_b_c_d_e_f", ScreenshotNames.expand("a/b\\c:d*e?f", "", ""));
    }

    @Test
    void fallsBackToNonEmptyPrefix() {
        assertFalse(ScreenshotNames.expand("...", "", "").isEmpty());
        assertEquals("neoshot", ScreenshotNames.expand("", "", ""));
    }

    @Test
    void appendsSuffixWhenFileExists(@TempDir Path directory) throws Exception {
        Files.createFile(directory.resolve("shot.png"));
        Files.createFile(directory.resolve("shot_2.png"));

        assertEquals(directory.resolve("shot_3.png"),
                ScreenshotNames.uniquePath(directory, "shot", FileFormat.PNG));
        assertTrue(Files.exists(directory.resolve("shot.jpg")) == false);
    }
}
