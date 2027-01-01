package dev.delesk1jx.neoshot;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * Windows clipboard fallback used when the AWT toolkit is unavailable or was initialized in
 * headless mode (Minecraft sets {@code java.awt.headless=true} in its client main class).
 */
final class WindowsClipboard {
    private static final long TIMEOUT_SECONDS = 15L;
    private static final String SET_IMAGE_SCRIPT = String.join("\n",
            "$ErrorActionPreference = 'Stop'",
            "Add-Type -AssemblyName System.Windows.Forms",
            "Add-Type -AssemblyName System.Drawing",
            "$img = [System.Drawing.Image]::FromFile($env:NEOSHOT_CLIPBOARD_PNG)",
            "try { [System.Windows.Forms.Clipboard]::SetImage($img) } finally { $img.Dispose() }",
            "");

    private WindowsClipboard() {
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
            outputLog = Files.createTempFile("neoshot-powershell-", ".log");
            String encoded = Base64.getEncoder().encodeToString(SET_IMAGE_SCRIPT.getBytes(StandardCharsets.UTF_16LE));
            ProcessBuilder builder = new ProcessBuilder(
                    "powershell.exe",
                    "-NoProfile",
                    "-NonInteractive",
                    "-STA",
                    "-WindowStyle", "Hidden",
                    "-EncodedCommand", encoded);
            builder.environment().put("NEOSHOT_CLIPBOARD_PNG", temporary.toAbsolutePath().toString());
            builder.redirectErrorStream(true);
            builder.redirectOutput(outputLog.toFile());
            process = builder.start();
            if (!process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                process.waitFor(2L, TimeUnit.SECONDS);
                throw new IOException("powershell timed out while copying the image");
            }
            if (process.exitValue() != 0) {
                String message = Files.readString(outputLog, StandardCharsets.UTF_8).trim();
                throw new IOException(message.isEmpty()
                        ? "powershell exited with code " + process.exitValue()
                        : message);
            }
        } finally {
            if (process != null && process.isAlive()) {
                process.destroyForcibly();
            }
            try {
                Files.deleteIfExists(temporary);
            } catch (IOException ignored) {
                // The temporary PNG can stay in the temp folder if another process still holds it.
            }
            if (outputLog != null) {
                try {
                    Files.deleteIfExists(outputLog);
                } catch (IOException ignored) {
                    // Diagnostic output only; safe to leave in the temp folder.
                }
            }
        }
    }
}
