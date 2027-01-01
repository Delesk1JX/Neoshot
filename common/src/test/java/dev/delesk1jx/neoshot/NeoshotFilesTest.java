package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NeoshotFilesTest {
    @Test
    void atomicallyReplacesTargetAndLeavesNoTempFiles(@TempDir Path directory) throws Exception {
        Path target = directory.resolve("shot.png");
        Files.writeString(target, "reserved");

        NeoshotFiles.writeAtomically(target, temp -> Files.writeString(temp, "encoded"));

        assertEquals("encoded", Files.readString(target));
        assertEquals(1L, countFiles(directory));
    }

    @Test
    void cleansTempFileAndKeepsTargetWhenEncodingFails(@TempDir Path directory) throws Exception {
        Path target = directory.resolve("shot.png");
        Files.writeString(target, "reserved");

        assertThrows(IOException.class, () -> NeoshotFiles.writeAtomically(target, temp -> {
            Files.writeString(temp, "partial");
            throw new IOException("encoder failed");
        }));

        assertEquals("reserved", Files.readString(target));
        assertEquals(1L, countFiles(directory));
        try (Stream<Path> files = Files.list(directory)) {
            assertFalse(files.anyMatch(path -> path.getFileName().toString().endsWith(".tmp")));
        }
        assertTrue(Files.exists(target));
    }

    private static long countFiles(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.count();
        }
    }
}
