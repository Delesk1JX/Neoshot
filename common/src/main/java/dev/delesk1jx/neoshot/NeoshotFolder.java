package dev.delesk1jx.neoshot;

import java.awt.Desktop;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** Opens a folder in the operating system's file manager. */
public final class NeoshotFolder {
    private NeoshotFolder() {
    }

    public static void open(Path directory) throws IOException {
        Path absolute = directory.toAbsolutePath().normalize();
        Files.createDirectories(absolute);
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        try {
            if (os.contains("win")) {
                new ProcessBuilder("explorer.exe", absolute.toString()).start();
                return;
            }
            if (os.contains("mac")) {
                new ProcessBuilder("open", absolute.toString()).start();
                return;
            }
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(absolute.toFile());
                return;
            }
            new ProcessBuilder("xdg-open", absolute.toString()).start();
        } catch (IOException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IOException(exception.getMessage(), exception);
        }
    }
}
