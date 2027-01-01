package dev.delesk1jx.neoshot.legacy;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import dev.delesk1jx.neoshot.CaptureQueue;
import dev.delesk1jx.neoshot.CaptureResolution;
import dev.delesk1jx.neoshot.ConfigStore;
import dev.delesk1jx.neoshot.Countdown;
import dev.delesk1jx.neoshot.FileFormat;
import dev.delesk1jx.neoshot.NeoshotClipboard;
import dev.delesk1jx.neoshot.NeoshotConfig;
import dev.delesk1jx.neoshot.NeoshotFolder;
import dev.delesk1jx.neoshot.ScreenshotContext;
import dev.delesk1jx.neoshot.ScreenshotNames;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/** Shared client logic for the 1.20.1 Forge and 1.21.1 NeoForge builds. */
public final class NeoshotLegacy {
    public static final String MOD_ID = "neoshot";
    private static final Logger LOGGER = LoggerFactory.getLogger("neoshot");
    private static final CaptureQueue IO = new CaptureQueue("Neoshot screenshot writer");

    private static volatile NeoshotConfig config = NeoshotConfig.defaults();
    private static ConfigStore configStore;
    private static Platform platform;
    private static KeyMapping captureKey;
    private static LegacyCaptureTask activeTask;
    private static Countdown countdown;
    private static int lastCountdownSecond;
    private static int captureCounter;
    private static long lastCountdownNanos;
    private static volatile boolean capturing;

    private NeoshotLegacy() {
    }

    /** Called once from the client-only loader bootstrap. */
    public static void configure(Path configDirectory, Platform hooks) {
        platform = hooks;
        configStore = new ConfigStore(configDirectory);
        config = configStore.load(message -> LOGGER.warn("Neoshot configuration: {}", message));
        IO.installShutdownHook(10L, TimeUnit.SECONDS);
    }

    public static void setCaptureKey(KeyMapping mapping) {
        captureKey = mapping;
    }

    public static NeoshotConfig config() {
        return config.copy();
    }

    public static Path configPath() {
        return configStore == null ? Path.of("config", "neoshot.json") : configStore.file();
    }

    public static void saveConfig(NeoshotConfig newConfig) {
        NeoshotConfig normalized = newConfig.normalized();
        config = normalized;
        if (configStore == null) {
            return;
        }
        try {
            configStore.save(normalized);
        } catch (Exception exception) {
            LOGGER.error("Could not save Neoshot configuration to {}", configStore.file(), exception);
            sendMessage(Component.translatable("neoshot.message.save_failed", exception.getMessage()).withStyle(ChatFormatting.RED));
        }
    }

    /** Called by the keyboard mixin whenever the vanilla screenshot key is about to run. */
    public static void onCaptureKey(int key, int scanCode) {
        if (captureKey != null && captureKey.matches(key, scanCode)) {
            startCapture();
        }
    }

    public static boolean overrideScreenshotKey() {
        return config.overrideScreenshotKey;
    }

    /** Called by the keyboard mixin at the vanilla Screenshot.grab call. */
    public static void onVanillaScreenshotKey() {
        startCapture();
    }

    public static boolean isCapturing() {
        return capturing;
    }

    public static boolean isCountdownActive() {
        return countdown != null;
    }

    public static int countdownSecondsRemaining() {
        Countdown active = countdown;
        return active == null ? 0 : active.secondsRemaining();
    }

    /** Largest width or height accepted by the current GPU, also capped by the configuration format. */
    public static int maxDimension() {
        return Math.min(NeoshotConfig.MAX_DIMENSION, currentMaxTextureSize());
    }

    /** Adjusts the GUI scale computed while the main framebuffer is temporarily enlarged. */
    public static int adjustGuiScale(Window window, int calculatedScale, int requestedScale) {
        LegacyCaptureTask task = activeTask;
        if (task == null) {
            return calculatedScale;
        }
        if (task.config.disableGuiScaling) {
            return Math.max(1, task.originalGuiScale);
        }
        if (requestedScale == 0) {
            return calculatedScale;
        }
        float ratio = Math.min(
                (float) task.targetWidth / (float) task.originalWidth,
                (float) task.targetHeight / (float) task.originalHeight);
        return Math.max(1, Math.round(calculatedScale * ratio));
    }

    public static void startCapture() {
        requestCapture(false);
    }

    /**
     * Handles a capture request from the keybind or a command.
     *
     * @param reportBusy whether to tell the player that a capture is already running
     * @return true when the request was accepted, a countdown was cancelled, or a capture started
     */
    public static boolean requestCapture(boolean reportBusy) {
        return requestCapture(reportBusy, null);
    }

    /** Optional countdown override is used only for this request and does not change the saved config. */
    public static boolean requestCapture(boolean reportBusy, Integer countdownOverride) {
        if (activeTask != null) {
            if (reportBusy) {
                sendMessage(Component.translatable("neoshot.command.busy").withStyle(ChatFormatting.RED));
            }
            return false;
        }
        if (countdown != null) {
            cancelCountdown();
            return true;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();
        NeoshotConfig snapshot = config.copy();
        if (countdownOverride != null) {
            snapshot.countdownSeconds = NeoshotConfig.clamp(countdownOverride,
                    NeoshotConfig.MIN_COUNTDOWN_SECONDS, NeoshotConfig.MAX_COUNTDOWN_SECONDS);
        }
        int[] resolved = resolveOrReport(snapshot, window);
        if (resolved == null) {
            return false;
        }
        if (snapshot.countdownSeconds > 0) {
            startCountdown(snapshot.countdownSeconds);
            return true;
        }
        return startCaptureNow(snapshot, resolved[0], resolved[1]);
    }

    private static int[] resolveOrReport(NeoshotConfig snapshot, Window window) {
        try {
            return CaptureResolution.resolve(snapshot, window.getWidth(), window.getHeight(), currentMaxTextureSize());
        } catch (CaptureResolution.InvalidResolutionException exception) {
            LOGGER.warn("Capture request rejected: {}", exception.getMessage());
            if (exception.reason() == CaptureResolution.Reason.TOO_MANY_PIXELS) {
                sendMessage(Component.translatable("neoshot.message.too_many_pixels",
                        exception.requestedWidth(), exception.requestedHeight(), CaptureResolution.MAX_MEGAPIXELS).withStyle(ChatFormatting.RED));
            } else {
                sendMessage(Component.translatable("neoshot.message.bad_resolution",
                        exception.requestedWidth(), exception.requestedHeight(), exception.limit()).withStyle(ChatFormatting.RED));
            }
            return null;
        }
    }

    private static void startCountdown(int seconds) {
        countdown = new Countdown(seconds);
        lastCountdownSecond = seconds;
        lastCountdownNanos = System.nanoTime();
        LOGGER.info("Starting screenshot countdown: {} seconds", seconds);
        showCountdown(seconds);
    }

    private static void cancelCountdown() {
        if (countdown == null) {
            return;
        }
        countdown = null;
        clearOverlay();
        LOGGER.info("Screenshot countdown cancelled");
        sendMessage(Component.translatable("neoshot.message.countdown_cancelled"));
    }

    private static void finishCountdown() {
        countdown = null;
        clearOverlay();
        NeoshotConfig snapshot = config.copy();
        Minecraft minecraft = Minecraft.getInstance();
        int[] resolved = resolveOrReport(snapshot, minecraft.getWindow());
        if (resolved != null) {
            startCaptureNow(snapshot, resolved[0], resolved[1]);
        }
    }

    private static void showCountdown(int seconds) {
        Minecraft minecraft = Minecraft.getInstance();
        Component message = Component.translatable("neoshot.message.countdown", seconds);
        try {
            minecraft.gui.setOverlayMessage(message, false);
        } catch (RuntimeException throwable) {
            LOGGER.warn("Could not show the countdown on the action bar", throwable);
        }
        if (minecraft.level == null) {
            sendMessage(message);
        }
        LOGGER.info("Screenshot countdown: {} s", seconds);
    }

    private static void clearOverlay() {
        try {
            Minecraft.getInstance().gui.setOverlayMessage(Component.empty(), false);
        } catch (RuntimeException ignored) {
            // The screen or HUD may be unavailable while the client is closing.
        }
    }

    private static boolean startCaptureNow(NeoshotConfig snapshot, int targetWidth, int targetHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();

        CaptureQueue.Reservation reservation = IO.tryReserve(targetWidth, targetHeight);
        if (reservation == null) {
            sendMessage(Component.translatable("neoshot.message.queue_full").withStyle(ChatFormatting.RED));
            return false;
        }

        Path file = null;
        int nextCounter = captureCounter + 1;
        if (snapshot.saveFile) {
            try {
                Path directory = screenshotsDirectory();
                Files.createDirectories(directory);
                ScreenshotContext context = nameContext(minecraft, LocalDateTime.now(), nextCounter);
                String prefix = ScreenshotNames.expand(snapshot.filenamePattern, context,
                        targetWidth, targetHeight, snapshot.format);
                file = ScreenshotNames.reservePath(directory, prefix, snapshot.format);
            } catch (Exception exception) {
                reservation.release();
                LOGGER.error("Could not prepare the screenshot folder", exception);
                sendMessage(Component.translatable("neoshot.message.capture_failed", exception.getMessage()).withStyle(ChatFormatting.RED));
                return false;
            }
        }

        int originalGuiScale = Math.max(1, (int) Math.round(window.getGuiScale()));
        LegacyCaptureTask task = new LegacyCaptureTask(snapshot, file, reservation, targetWidth, targetHeight,
                window.getWidth(), window.getHeight(), originalGuiScale, minecraft.options.hideGui);
        activeTask = task;
        capturing = true;
        try {
            window.setWidth(targetWidth);
            window.setHeight(targetHeight);
            if (snapshot.hideHud) {
                minecraft.options.hideGui = true;
            }
            minecraft.resizeDisplay();
            captureCounter = nextCounter;
            LOGGER.info("Starting {}x{} capture (window was {}x{})", targetWidth, targetHeight,
                    task.originalWidth, task.originalHeight);
            return true;
        } catch (RuntimeException | Error throwable) {
            activeTask = null;
            capturing = false;
            try {
                restoreWindow(minecraft, task, task.originalWidth, task.originalHeight, false);
            } finally {
                cancelReservation(task);
            }
            if (throwable instanceof Error error) {
                throw error;
            }
            LOGGER.error("Could not start a Neoshot capture", throwable);
            sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(throwable.getMessage())).withStyle(ChatFormatting.RED));
            return false;
        }
    }

    /** Called from the Minecraft mixin after GameRenderer.render() on every frame. */
    public static void afterRender() {
        if (countdown != null) {
            updateCountdown();
            return;
        }

        LegacyCaptureTask task = activeTask;
        if (task == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();
        int[] physicalSize = physicalFramebuffer(window);
        boolean physicalKnown = physicalSize[0] > 0 && physicalSize[1] > 0;
        boolean sizeChanged = physicalKnown
                ? physicalSize[0] != task.originalWidth || physicalSize[1] != task.originalHeight
                : true;
        if (sizeChanged) {
            // Something else changed the framebuffer while we were waiting (for example a fullscreen toggle).
            activeTask = null;
            capturing = false;
            int restoreWidth = physicalKnown ? physicalSize[0] : task.originalWidth;
            int restoreHeight = physicalKnown ? physicalSize[1] : task.originalHeight;
            try {
                restoreWindow(minecraft, task, restoreWidth, restoreHeight, true);
            } finally {
                cancelReservation(task);
            }
            LOGGER.warn("Capture cancelled because the physical window size changed from {}x{} to {}x{}",
                    task.originalWidth, task.originalHeight, restoreWidth, restoreHeight);
            sendMessage(Component.translatable("neoshot.message.capture_failed", "the window size changed").withStyle(ChatFormatting.RED));
            return;
        }

        if (!task.frameFinished()) {
            return;
        }

        NativeImage image = null;
        Throwable failure = null;
        try {
            image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget());
        } catch (RuntimeException | Error throwable) {
            failure = throwable;
        }

        activeTask = null;
        capturing = false;
        restoreWindow(minecraft, task, task.originalWidth, task.originalHeight, true);

        if (failure instanceof Error error) {
            throw error;
        }
        if (failure != null) {
            cancelReservation(task);
            LOGGER.error("Could not grab the Neoshot frame", failure);
            sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(failure.getMessage())).withStyle(ChatFormatting.RED));
            return;
        }

        handleImage(minecraft, task, image);
    }

    private static void updateCountdown() {
        Countdown active = countdown;
        if (active == null) {
            return;
        }
        long now = System.nanoTime();
        if (isWindowMinimized(Minecraft.getInstance().getWindow())) {
            lastCountdownNanos = now;
            return;
        }
        long elapsed = Math.max(0L, now - lastCountdownNanos);
        lastCountdownNanos = now;
        active.advance(elapsed);
        if (active.finished()) {
            finishCountdown();
            return;
        }
        int remaining = active.secondsRemaining();
        if (remaining != lastCountdownSecond) {
            lastCountdownSecond = remaining;
            showCountdown(remaining);
        }
    }

    private static boolean isWindowMinimized(Window window) {
        try {
            return GLFW.glfwGetWindowAttrib(window.getWindow(), GLFW.GLFW_ICONIFIED) != 0;
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private static void handleImage(Minecraft minecraft, LegacyCaptureTask task, NativeImage image) {
        boolean handedOff = false;
        boolean closedHere = false;
        try {
            if (platform != null) {
                try {
                    platform.onImageCaptured(image, task.targetFile, task.config.copy());
                } catch (RuntimeException listenerFailure) {
                    LOGGER.error("A Neoshot capture listener failed", listenerFailure);
                }
            }

            boolean save = task.config.saveFile && task.targetFile != null;
            boolean copy = task.config.copyToClipboard;
            if (!save && !copy) {
                image.close();
                closedHere = true;
                task.reservation.release();
                return;
            }

            FileFormat format = task.config.format;
            int jpegQuality = task.config.jpegQuality;
            boolean showIndicator = task.config.showSaveIndicator;
            Path file = task.targetFile;
            handedOff = IO.submit(task.reservation,
                    () -> finishImage(minecraft, image, file, save, copy, format, jpegQuality, showIndicator),
                    () -> {
                        image.close();
                        deleteReservedFile(file);
                    });
            if (handedOff && showIndicator) {
                showOverlay(Component.translatable(save ? "neoshot.message.saving" : "neoshot.message.copying"));
            }
            if (!handedOff) {
                image.close();
                closedHere = true;
                deleteReservedFile(file);
                task.reservation.release();
                sendMessage(Component.translatable("neoshot.message.queue_full").withStyle(ChatFormatting.RED));
            }
        } finally {
            if (!handedOff && !closedHere) {
                image.close();
                deleteReservedFile(task.targetFile);
                task.reservation.release();
            }
        }
    }

    private static void finishImage(Minecraft minecraft, NativeImage image, Path file, boolean save, boolean copy,
                                    FileFormat format, int jpegQuality, boolean showIndicator) {
        boolean saved = false;
        Exception saveFailure = null;
        boolean copied = false;
        Exception copyFailure = null;
        try {
            if (save) {
                try {
                    NativeImageWriter.write(image, file, format, jpegQuality);
                    saved = true;
                } catch (Exception writeFailure) {
                    saveFailure = writeFailure;
                    deleteReservedFile(file);
                    LOGGER.error("Could not write Neoshot screenshot to {}", file, writeFailure);
                }
            }
            if (copy) {
                try {
                    int[] pixels = image.getPixelsRGBA();
                    NeoshotClipboard.abgrToArgbInPlace(pixels);
                    NeoshotClipboard.copyArgb(pixels, image.getWidth(), image.getHeight());
                    copied = true;
                } catch (Exception clipboardFailure) {
                    copyFailure = clipboardFailure;
                    LOGGER.warn("Could not copy the Neoshot screenshot to the clipboard", clipboardFailure);
                }
            }
        } finally {
            image.close();
        }

        final boolean wasSaved = saved;
        final boolean wasCopied = copied;
        final Exception writeFailure = saveFailure;
        final Exception clipboardFailure = copyFailure;
        try {
            minecraft.execute(() -> {
                if (showIndicator) {
                    clearOverlay();
                }
                if (wasSaved) {
                    if (platform != null) {
                        try {
                            platform.onFileSaved(file);
                        } catch (RuntimeException listenerFailure) {
                            LOGGER.error("A Neoshot save listener failed", listenerFailure);
                        }
                    }
                }
                if (writeFailure != null) {
                    sendMessage(Component.translatable("neoshot.message.save_failed",
                            String.valueOf(writeFailure.getMessage())).withStyle(ChatFormatting.RED));
                } else if (wasSaved && wasCopied) {
                    sendSavedMessage(file, true);
                } else if (wasSaved) {
                    sendSavedMessage(file, false);
                } else if (wasCopied) {
                    sendMessage(Component.translatable("neoshot.message.copied"));
                }
                if (clipboardFailure != null) {
                    sendMessage(Component.translatable("neoshot.message.clipboard_failed",
                            String.valueOf(clipboardFailure.getMessage())).withStyle(ChatFormatting.RED));
                }
            });
        } catch (RuntimeException scheduleFailure) {
            LOGGER.warn("Could not schedule the screenshot notification", scheduleFailure);
        }
    }

    private static void cancelReservation(LegacyCaptureTask task) {
        try {
            deleteReservedFile(task.targetFile);
        } finally {
            task.reservation.release();
        }
    }

    private static void deleteReservedFile(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException exception) {
            LOGGER.warn("Could not remove reserved screenshot file {}", file, exception);
        }
    }

    private static void restoreWindow(Minecraft minecraft, LegacyCaptureTask task, int width, int height, boolean resize) {
        Window window = minecraft.getWindow();
        window.setWidth(width);
        window.setHeight(height);
        minecraft.options.hideGui = task.originalHideGui;
        if (resize) {
            minecraft.resizeDisplay();
        }
    }

    /** Queries the real GLFW framebuffer size, ignoring the temporary capture dimensions. */
    private static int[] physicalFramebuffer(Window window) {
        try {
            IntBuffer width = BufferUtils.createIntBuffer(1);
            IntBuffer height = BufferUtils.createIntBuffer(1);
            GLFW.glfwGetFramebufferSize(window.getWindow(), width, height);
            return new int[]{width.get(0), height.get(0)};
        } catch (RuntimeException throwable) {
            LOGGER.warn("Could not query the physical framebuffer size", throwable);
            return new int[]{0, 0};
        }
    }

    private static int currentMaxTextureSize() {
        try {
            int limit = GL11.glGetInteger(GL11.GL_MAX_TEXTURE_SIZE);
            if (limit > 0) {
                return limit;
            }
        } catch (RuntimeException throwable) {
            LOGGER.warn("Could not query the OpenGL texture limit", throwable);
        }
        return 16384;
    }

    public static String previewFileName(NeoshotConfig config, int width, int height) {
        FileFormat format = config.format == null ? FileFormat.PNG : config.format;
        ScreenshotContext context = nameContext(Minecraft.getInstance(), LocalDateTime.now(), captureCounter + 1);
        return ScreenshotNames.expand(config.filenamePattern, context, width, height, format) + format.extension();
    }

    private static ScreenshotContext nameContext(Minecraft minecraft, LocalDateTime now, int counter) {
        String dimension = "no_world";
        String biome = "no_world";
        String player = "no_player";
        try {
            if (minecraft.player != null) {
                player = minecraft.player.getScoreboardName();
                dimension = minecraft.player.level().dimension().location().getPath();
                biome = minecraft.player.level().getBiome(minecraft.player.blockPosition()).unwrapKey()
                        .map(key -> key.location().getPath()).orElse("unknown");
            } else if (minecraft.level != null) {
                dimension = minecraft.level.dimension().location().getPath();
            }
        } catch (RuntimeException ignored) {
            // The world or player can disappear while settings are being rendered.
        }
        return new ScreenshotContext(ScreenshotNames.timestamp(now), ScreenshotNames.date(now),
                currentWorldName(minecraft), dimension, biome, player, ScreenshotNames.counter(counter));
    }

    private static void showOverlay(Component message) {
        Minecraft minecraft = Minecraft.getInstance();
        Runnable task = () -> {
            try {
                minecraft.gui.setOverlayMessage(message, false);
            } catch (RuntimeException throwable) {
                LOGGER.warn("Could not show the action bar message", throwable);
            }
        };
        if (minecraft.isSameThread()) {
            task.run();
        } else {
            try {
                minecraft.execute(task);
            } catch (RuntimeException exception) {
                LOGGER.warn("Could not schedule the action bar message", exception);
            }
        }
    }

    private static String currentWorldName(Minecraft minecraft) {
        try {
            if (minecraft.getSingleplayerServer() != null) {
                return minecraft.getSingleplayerServer().getWorldData().getLevelName();
            }
            if (minecraft.getCurrentServer() != null) {
                return minecraft.getCurrentServer().name;
            }
        } catch (RuntimeException ignored) {
            // The world or connection can disappear while a capture is being prepared.
        }
        return "no_world";
    }

    private static Path screenshotsDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve(Screenshot.SCREENSHOT_DIR);
    }

    public static boolean openScreenshotsFolder() {
        try {
            NeoshotFolder.open(screenshotsDirectory());
            return true;
        } catch (Exception exception) {
            LOGGER.error("Could not open the screenshots folder", exception);
            sendMessage(Component.translatable("neoshot.message.folder_failed",
                    String.valueOf(exception.getMessage())).withStyle(ChatFormatting.RED));
            return false;
        }
    }

    private static void sendSavedMessage(Path file, boolean copied) {
        Minecraft minecraft = Minecraft.getInstance();
        Component link = Component.literal(file.getFileName().toString())
                .withStyle(ChatFormatting.UNDERLINE)
                .withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, file.toAbsolutePath().toString())));
        Component message = Component.translatable(copied ? "neoshot.message.saved_and_copied" : "neoshot.message.saved", link);
        try {
            minecraft.gui.getChat().addMessage(message);
        } catch (RuntimeException throwable) {
            LOGGER.warn("Could not show the screenshot chat message", throwable);
        }
    }

    public static void sendMessage(Component message) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            Runnable task = () -> minecraft.gui.getChat().addMessage(message);
            if (minecraft.isSameThread()) {
                task.run();
            } else {
                minecraft.execute(task);
            }
        } catch (RuntimeException throwable) {
            LOGGER.warn("Could not show a Neoshot message", throwable);
        }
    }
}
