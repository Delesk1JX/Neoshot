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
    private MacClipboard() {
    }

    static void copyArgb(int[] pixels, int width, int height) throws Exception {
        BufferedImage image = NeoshotClipboard.createImage(pixels, width, height);
        Path temporary = Files.createTempFile("neoshot-clipboard-", ".png");
        try {
            if (!ImageIO.write(image, "png", temporary.toFile())) {
                throw new IOException("No PNG encoder is available");
            }
            ProcessBuilder builder = new ProcessBuilder(
                    "osascript",
                    "-e", "on run argv",
                    "-e", "set the clipboard to (read (POSIX file (item 1 of argv)) as \u00abclass PNGf\u00bb)",
                    "-e", "end run",
                    temporary.toAbsolutePath().toString());
            builder.redirectErrorStream(true);
            Process process = builder.start();
            byte[] output = process.getInputStream().readAllBytes();
            if (!process.waitFor(15, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("osascript timed out while copying the image");
            }
            if (process.exitValue() != 0) {
                String message = new String(output, StandardCharsets.UTF_8).trim();
                throw new IOException(message.isEmpty()
                        ? "osascript exited with code " + process.exitValue()
                        : message);
            }
        } finally {
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // The temporary PNG can stay in the temp folder if the OS still holds it.
            }
        }
    }
}
