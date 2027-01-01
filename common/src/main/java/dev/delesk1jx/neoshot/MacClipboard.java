package dev.delesk1jx.neoshot;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * macOS clipboard implementation. Minecraft runs with -XstartOnFirstThread on macOS,
 * where AWT's Toolkit conflicts with the GLFW main thread, so osascript owns the clipboard instead.
 */
final class MacClipboard {
    private static final long TIMEOUT_SECONDS = 15L;

    private MacClipboard() {
    }

    static void copyArgb(int[] pixels, int width, int height) throws Exception {
        BufferedImage image = NeoshotClipboard.createImage(pixels, width, height);
        Path temporary = Files.createTempFile("neoshot-clipboard-", ".png");
        Path outputLog = null;
        Process process = null;
        try {
            if (!ImageIO.write(image, "png", temporary.toFile())) {
                throw new IOException("No PNG encoder is available");
            }
            outputLog = Files.createTempFile("neoshot-osascript-", ".log");
            ProcessBuilder builder = new ProcessBuilder(
                    "osascript",
                    "-e", "on run argv",
                    "-e", "set the clipboard to (read (POSIX file (item 1 of argv)) as \u00abclass PNGf\u00bb)",
                    "-e", "end run",
                    temporary.toAbsolutePath().toString());
            builder.redirectErrorStream(true);
            builder.redirectOutput(outputLog.toFile());
            process = builder.start();
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor(2L, TimeUnit.SECONDS);
                throw new IOException("osascript timed out while copying the image");
            }
            if (process.exitValue() != 0) {
                String message = Files.readString(outputLog, StandardCharsets.UTF_8).trim();
                throw new IOException(message.isEmpty()
                        ? "osascript exited with code " + process.exitValue()
                        : message);
            }
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // The temporary PNG can stay in the temp folder if the OS still holds it.
            }
            if (outputLog != null) {
                try {
                    Files.deleteIfExists(outputLog);
                } catch (IOException ignored) {
                    // The log is only diagnostic output in the temp folder.
                }
            }
        }
    }
}
