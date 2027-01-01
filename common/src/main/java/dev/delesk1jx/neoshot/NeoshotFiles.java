package dev.delesk1jx.neoshot;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Atomic file helpers for screenshot output. */
public final class NeoshotFiles {
    private NeoshotFiles() {
    }

    @FunctionalInterface
    public interface TempWriter {
        void write(Path tempFile) throws IOException;
    }

    /**
     * Encodes into a temporary sibling file and atomically replaces the target only after encoding succeeds.
     * The temporary file is removed when writing or moving fails.
     */
    public static void writeAtomically(Path target, TempWriter writer) throws IOException {
        Path parent = target.getParent();
        if (parent == null) {
            throw new IOException("Screenshot path has no parent directory: " + target);
        }
        Files.createDirectories(parent);
        String prefix = "." + target.getFileName() + ".";
        if (prefix.length() < 3) {
            prefix = "neoshot.";
        }
        Path temp = Files.createTempFile(parent, prefix, ".tmp");
        boolean moved = false;
        try {
            writer.write(temp);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
            moved = true;
        } finally {
            if (!moved) {
                Files.deleteIfExists(temp);
            }
        }
    }
}
