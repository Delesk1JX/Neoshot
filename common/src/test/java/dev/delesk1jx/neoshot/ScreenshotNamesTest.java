package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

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
    void expandsSizeAndFormatPlaceholders() {
        assertEquals("shot_3840x2160_png_2026",
                ScreenshotNames.expand("shot_%width%x%height%_%format%_2026", "", "", 3840, 2160, FileFormat.PNG));
        assertEquals("shot_jpg", ScreenshotNames.expand("shot_%format%", "", "", 0, 0, FileFormat.JPG));
    }

    @Test
    void expandsExtendedPlaceholders() {
        ScreenshotContext context = new ScreenshotContext(
                "2027-01-01_12.30.00", "2027-01-01", "My World", "the_nether", "cherry_grove", "Steve", "00042");
        assertEquals("shot_2027-01-01_the_nether_cherry_grove_Steve_00042_1920x1080_png",
                ScreenshotNames.expand("shot_%date%_%dimension%_%biome%_%player%_%counter%_%width%x%height%_%format%",
                        context, 1920, 1080, FileFormat.PNG));
        assertEquals("00001", ScreenshotNames.counter(1));
        assertEquals("2027-01-01", ScreenshotNames.date(java.time.LocalDateTime.of(2027, 1, 1, 12, 30)));
    }

    @Test
    void removesPathSeparatorsAndReservedCharacters() {
        assertEquals("a_b_c_d_e_f", ScreenshotNames.expand("a/b\\c:d*e?f", "", ""));
    }

    @Test
    void fallsBackToNonEmptyPrefix() {
        assertFalse(ScreenshotNames.expand("...", "", "").isEmpty());
        assertEquals("neoshot", ScreenshotNames.expand("", "", ""));
        assertEquals("neoshot", ScreenshotNames.sanitize(".".repeat(200) + "x"));
    }

    @Test
    void limitsNamesByUtf8BytesWithoutSplittingEmoji() {
        String emoji = "\uD83C\uDF33";
        String truncated = ScreenshotNames.sanitize("a".repeat(179) + emoji);
        assertEquals("a".repeat(179), truncated);

        String exact = ScreenshotNames.sanitize("a".repeat(176) + emoji);
        assertEquals("a".repeat(176) + emoji, exact);
        assertTrue(exact.getBytes(StandardCharsets.UTF_8).length <= 180);
    }

    @Test
    void limitsLongCjkNamesByUtf8Bytes() {
        String cjk = ScreenshotNames.sanitize("字".repeat(90));
        assertEquals(60, cjk.codePointCount(0, cjk.length()));
        assertEquals(180, cjk.getBytes(StandardCharsets.UTF_8).length);
    }

    @Test
    void avoidsWindowsReservedNames() {
        assertEquals("_CON", ScreenshotNames.sanitize("CON"));
        assertEquals("_nul", ScreenshotNames.sanitize("nul"));
        assertEquals("_COM1", ScreenshotNames.sanitize("COM1"));
        assertEquals("CONSOLE", ScreenshotNames.sanitize("CONSOLE"));
    }

    @Test
    void reservesSuffixWhenFileExists(@TempDir Path directory) throws Exception {
        Files.createFile(directory.resolve("shot.png"));
        Files.createFile(directory.resolve("shot_2.png"));

        Path reserved = ScreenshotNames.reservePath(directory, "shot", FileFormat.PNG);

        assertEquals(directory.resolve("shot_3.png"), reserved);
        assertTrue(Files.exists(reserved));
        assertFalse(Files.exists(directory.resolve("shot.jpg")));
    }

    @Test
    void reservesUniquePathsUnderConcurrency(@TempDir Path directory) throws Exception {
        int count = 16;
        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<Path>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                futures.add(pool.submit(() -> ScreenshotNames.reservePath(directory, "shot", FileFormat.PNG)));
            }
            Set<Path> paths = new HashSet<>();
            for (Future<Path> future : futures) {
                Path path = future.get();
                paths.add(path);
                assertTrue(Files.exists(path));
            }
            assertEquals(count, paths.size());
        } finally {
            pool.shutdownNow();
        }
    }
}
