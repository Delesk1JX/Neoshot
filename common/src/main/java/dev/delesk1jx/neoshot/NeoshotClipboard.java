package dev.delesk1jx.neoshot;

import java.awt.image.BufferedImage;
import java.awt.image.ColorModel;
import java.awt.image.DataBufferInt;
import java.awt.image.Raster;
import java.awt.image.WritableRaster;
import java.io.IOException;
import java.util.Locale;

/** Copies an image to the operating system clipboard. */
public final class NeoshotClipboard {
    private NeoshotClipboard() {
    }

    /**
     * Must be called early on the client thread before AWT is initialized.
     * Minecraft's client main sets {@code java.awt.headless=true}; desktop clipboard access
     * requires clearing it before {@code GraphicsEnvironment} caches the headless state.
     * macOS is skipped because AWT conflicts with -XstartOnFirstThread there.
     */
    public static void prepare() {
        if (!isMac()) {
            System.setProperty("java.awt.headless", "false");
        }
    }

    /**
     * Copies an image to the system clipboard as a PNG-capable bitmap.
     * Pixels use the standard ARGB layout of {@link BufferedImage#TYPE_INT_ARGB}.
     */
    public static void copyArgb(int[] pixels, int width, int height) throws Exception {
        if (pixels == null || width <= 0 || height <= 0 || pixels.length < width * height) {
            throw new IllegalArgumentException("Invalid image size");
        }
        if (isMac()) {
            MacClipboard.copyArgb(pixels, width, height);
            return;
        }
        System.setProperty("java.awt.headless", "false");
        try {
            AwtClipboard.copyArgb(pixels, width, height);
        } catch (Exception | LinkageError awtFailure) {
            if (isWindows()) {
                try {
                    WindowsClipboard.copyArgb(pixels, width, height);
                    return;
                } catch (Exception windowsFailure) {
                    windowsFailure.addSuppressed(awtFailure);
                    throw windowsFailure;
                }
            }
            if (awtFailure instanceof Exception exception) {
                throw exception;
            }
            throw new IOException("Clipboard initialization failed", awtFailure);
        }
    }

    /**
     * Converts Minecraft's legacy NativeImage RGBA memory order (little-endian ABGR ints)
     * into the standard ARGB layout expected by {@link #copyArgb}. The array is changed in place.
     */
    public static void abgrToArgbInPlace(int[] pixels) {
        for (int i = 0; i < pixels.length; i++) {
            int pixel = pixels[i];
            pixels[i] = (pixel & 0xFF00FF00)
                    | ((pixel & 0xFF) << 16)
                    | ((pixel >>> 16) & 0xFF);
        }
    }

    static BufferedImage createImage(int[] pixels, int width, int height) {
        DataBufferInt buffer = new DataBufferInt(pixels, width * height);
        WritableRaster raster = Raster.createPackedRaster(buffer, width, height, width,
                new int[]{0x00FF0000, 0x0000FF00, 0x000000FF, 0xFF000000}, null);
        return new BufferedImage(ColorModel.getRGBdefault(), raster, false, null);
    }

    private static boolean isMac() {
        return osName().contains("mac");
    }

    private static boolean isWindows() {
        return osName().contains("win");
    }

    private static String osName() {
        return System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
    }
}
