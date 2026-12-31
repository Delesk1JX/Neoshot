package dev.delesk1jx.neoshot;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.CommandDispatcher;
import dev.delesk1jx.neoshot.mixin.WindowPaddingAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Client logic for the 26.4 build. The window framebuffer size drives the renderer's capture-sized targets. */
public final class NeoshotClient {
    public static final String MOD_ID = "neoshot";
    private static final Logger LOGGER = LoggerFactory.getLogger("neoshot");
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "Neoshot screenshot writer");
        thread.setDaemon(true);
        return thread;
    });

    private static volatile NeoshotConfig config = NeoshotConfig.defaults();
    private static ConfigStore configStore;
    private static Platform platform;
    private static KeyMapping captureKey;
    private static volatile Job activeJob;
    private static Countdown countdown;
    private static int lastCountdownSecond;
    private static long lastCountdownNanos;

    private NeoshotClient() {
    }

    public static void configure(Path configDirectory, Platform hooks) {
        platform = hooks;
        configStore = new ConfigStore(configDirectory);
        config = configStore.load(message -> LOGGER.warn("Neoshot configuration: {}", message));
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
            sendMessage(Component.translatable("neoshot.message.save_failed", String.valueOf(exception.getMessage())).withStyle(ChatFormatting.RED));
        }
    }

    public static void onKeyEvent(KeyEvent event) {
        if (captureKey != null && captureKey.matches(event)) {
            startCapture();
        }
    }

    public static boolean overrideScreenshotKey() {
        return config.overrideScreenshotKey;
    }

    public static void onVanillaScreenshotKey() {
        startCapture();
    }

    public static boolean isCapturing() {
        return activeJob != null;
    }

    public static boolean isCountdownActive() {
        return countdown != null;
    }

    public static int captureWidth() {
        Job job = activeJob;
        return job == null ? 0 : job.targetWidth;
    }

    public static int captureHeight() {
        Job job = activeJob;
        return job == null ? 0 : job.targetHeight;
    }

    public static int captureGuiWidth() {
        Job job = activeJob;
        return job == null ? 0 : job.guiWidth;
    }

    public static int captureGuiHeight() {
        Job job = activeJob;
        return job == null ? 0 : job.guiHeight;
    }

    public static int captureGuiScale() {
        Job job = activeJob;
        return job == null ? 1 : job.guiScale;
    }

    public static int maxDimension() {
        return Math.min(NeoshotConfig.MAX_DIMENSION, maxTextureSize());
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
        if (activeJob != null) {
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
        int[] resolved = resolveOrReport(snapshot, window);
        if (resolved == null) {
            return false;
        }
        if (snapshot.countdownSeconds > 0) {
            startCountdown(snapshot.countdownSeconds);
            return true;
        }
        startCaptureNow(snapshot, resolved[0], resolved[1]);
        return true;
    }

    private static int[] resolveOrReport(NeoshotConfig snapshot, Window window) {
        try {
            return CaptureResolution.resolve(snapshot, window.getWidth(), window.getHeight(), maxTextureSize());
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
            minecraft.gui.hud.setOverlayMessage(message, false);
        } catch (Throwable throwable) {
            LOGGER.warn("Could not show the countdown on the action bar", throwable);
        }
        if (minecraft.level == null) {
            sendMessage(message);
        }
        LOGGER.info("Screenshot countdown: {} s", seconds);
    }

    private static void clearOverlay() {
        try {
            Minecraft.getInstance().gui.hud.setOverlayMessage(Component.empty(), false);
        } catch (Throwable ignored) {
            // The screen or HUD may be unavailable while the client is closing.
        }
    }

    private static void startCaptureNow(NeoshotConfig snapshot, int targetWidth, int targetHeight) {
        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();

        Path file = null;
        if (snapshot.saveFile) {
            try {
                Path directory = screenshotsDirectory();
                Files.createDirectories(directory);
                String timestamp = ScreenshotNames.timestamp(LocalDateTime.now());
                String prefix = ScreenshotNames.expand(snapshot.filenamePattern, timestamp, currentWorldName(minecraft),
                        targetWidth, targetHeight, snapshot.format);
                file = ScreenshotNames.uniquePath(directory, prefix, snapshot.format);
            } catch (Exception exception) {
                LOGGER.error("Could not prepare the screenshot folder", exception);
                sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(exception.getMessage())).withStyle(ChatFormatting.RED));
                return;
            }
        }

        int[] physicalSize = queryRawFramebuffer(window);
        int physicalWidth = physicalSize[0] > 0 ? physicalSize[0] : window.getWidth();
        int physicalHeight = physicalSize[1] > 0 ? physicalSize[1] : window.getHeight();
        Job job = new Job(snapshot, file, targetWidth, targetHeight,
                window.getWidth(), window.getHeight(), window.getGuiScale(),
                window.getGuiScaledWidth(), window.getGuiScaledHeight(),
                window.getScreenWidth(), window.getScreenHeight(), false,
                physicalWidth, physicalHeight);

        float ratio = Math.min((float) targetWidth / (float) job.originalFramebufferWidth,
                (float) targetHeight / (float) job.originalFramebufferHeight);
        job.guiScale = snapshot.disableGuiScaling
                ? Math.max(1, job.originalGuiScale)
                : Math.max(1, Math.round(job.originalGuiScale * ratio));
        job.guiWidth = (int) Math.ceil((double) targetWidth / job.guiScale);
        job.guiHeight = (int) Math.ceil((double) targetHeight / job.guiScale);

        activeJob = job;
        try {
            window.setWidth(targetWidth);
            window.setHeight(targetHeight);
            if (snapshot.hideHud && !minecraft.gui.hud.isHidden()) {
                job.hudToggled = true;
                minecraft.gui.hud.toggle();
            }
            minecraft.resizeGui();
            LOGGER.info("Starting {}x{} capture (window was {}x{})", targetWidth, targetHeight,
                    job.originalFramebufferWidth, job.originalFramebufferHeight);
        } catch (Throwable throwable) {
            restore(minecraft, job);
            LOGGER.error("Could not start a Neoshot capture", throwable);
            sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(throwable.getMessage())).withStyle(ChatFormatting.RED));
        }
    }

    /** Called from the render mixin after GameRenderer.render(). */
    public static void afterRender() {
        if (countdown != null) {
            updateCountdown();
            return;
        }

        Job job = activeJob;
        if (job == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();
        int[] rawPhysical = queryRawFramebuffer(window);
        boolean physicalKnown = rawPhysical[0] > 0 && rawPhysical[1] > 0;
        if (!physicalKnown || rawPhysical[0] != job.originalPhysicalWidth || rawPhysical[1] != job.originalPhysicalHeight) {
            int restoreWidth = job.originalFramebufferWidth;
            int restoreHeight = job.originalFramebufferHeight;
            if (physicalKnown) {
                try {
                    int padding = ((WindowPaddingAccessor) (Object) window).neoshot$framebufferWidthPadding();
                    restoreWidth = Math.max(1, rawPhysical[0] - padding);
                    restoreHeight = rawPhysical[1];
                } catch (Throwable throwable) {
                    LOGGER.warn("Could not compute the restored framebuffer size", throwable);
                }
            }
            restore(minecraft, job, restoreWidth, restoreHeight);
            LOGGER.warn("Capture cancelled because the physical window size changed from {}x{} to {}x{}",
                    job.originalPhysicalWidth, job.originalPhysicalHeight, rawPhysical[0], rawPhysical[1]);
            sendMessage(Component.translatable("neoshot.message.capture_failed", "the window size changed").withStyle(ChatFormatting.RED));
            return;
        }

        if (!job.frameFinished()) {
            return;
        }

        try {
            RenderTarget target = minecraft.gameRenderer.mainRenderTarget();
            Screenshot.takeScreenshot(target, image -> handleImage(job, image));
        } catch (Throwable throwable) {
            restore(minecraft, job, job.originalFramebufferWidth, job.originalFramebufferHeight);
            LOGGER.error("Could not grab the Neoshot frame", throwable);
            sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(throwable.getMessage())).withStyle(ChatFormatting.RED));
            return;
        }

        restore(minecraft, job, job.originalFramebufferWidth, job.originalFramebufferHeight);
    }

    private static void updateCountdown() {
        Countdown active = countdown;
        if (active == null) {
            return;
        }
        long now = System.nanoTime();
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

    private static void restore(Minecraft minecraft, Job job) {
        restore(minecraft, job, job.originalFramebufferWidth, job.originalFramebufferHeight);
    }

    private static void restore(Minecraft minecraft, Job job, int width, int height) {
        activeJob = null;
        Window window = minecraft.getWindow();
        window.setWidth(width);
        window.setHeight(height);
        if (job.hudToggled) {
            job.hudToggled = false;
            minecraft.gui.hud.toggle();
        }
        minecraft.resizeGui();
        minecraft.gameRenderer.resize(width, height);
    }

    /** Queries the real window size in pixels, ignoring the temporary capture dimensions. */
    private static int[] queryRawFramebuffer(Window window) {
        try {
            Window.FramebufferSize size = window.queryFramebufferSize();
            return new int[]{size.width(), size.height()};
        } catch (Throwable throwable) {
            LOGGER.warn("Could not query the physical framebuffer size", throwable);
            return new int[]{0, 0};
        }
    }

    private static void handleImage(Job job, NativeImage image) {
        boolean handedOff = false;
        boolean closedHere = false;
        try {
            if (platform != null) {
                try {
                    platform.onImageCaptured(image, job.targetFile, job.config.copy());
                } catch (Throwable listenerFailure) {
                    LOGGER.error("A Neoshot capture listener failed", listenerFailure);
                }
            }

            boolean save = job.config.saveFile && job.targetFile != null;
            boolean copy = job.config.copyToClipboard;
            if (!save && !copy) {
                image.close();
                closedHere = true;
                return;
            }

            handedOff = true;
            FileFormat format = job.config.format;
            int jpegQuality = job.config.jpegQuality;
            Path file = job.targetFile;
            IO.execute(() -> finishImage(image, file, save, copy, format, jpegQuality));
        } finally {
            if (!handedOff && !closedHere) {
                image.close();
            }
        }
    }

    private static void finishImage(NativeImage image, Path file, boolean save, boolean copy,
                                    FileFormat format, int jpegQuality) {
        boolean saved = false;
        Throwable saveFailure = null;
        boolean copied = false;
        Throwable copyFailure = null;
        try {
            if (save) {
                try {
                    ImageWriter.write(image, file, format, jpegQuality);
                    saved = true;
                } catch (Throwable writeFailure) {
                    saveFailure = writeFailure;
                    LOGGER.error("Could not write Neoshot screenshot to {}", file, writeFailure);
                }
            }
            if (copy) {
                try {
                    int[] pixels = image.getPixels();
                    NeoshotClipboard.copyArgb(pixels, image.getWidth(), image.getHeight());
                    copied = true;
                } catch (Throwable clipboardFailure) {
                    copyFailure = clipboardFailure;
                    LOGGER.warn("Could not copy the Neoshot screenshot to the clipboard", clipboardFailure);
                }
            }
        } finally {
            image.close();
        }

        final boolean wasSaved = saved;
        final boolean wasCopied = copied;
        final Throwable writeFailure = saveFailure;
        final Throwable clipboardFailure = copyFailure;
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.execute(() -> {
            if (wasSaved) {
                if (platform != null) {
                    try {
                        platform.onFileSaved(file);
                    } catch (Throwable listenerFailure) {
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
    }

    private static int maxTextureSize() {
        try {
            int limit = RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSize();
            if (limit > 0) {
                return limit;
            }
        } catch (Throwable throwable) {
            LOGGER.warn("Could not query the GPU texture limit", throwable);
        }
        return 16384;
    }

    private static String currentWorldName(Minecraft minecraft) {
        try {
            if (minecraft.getSingleplayerServer() != null) {
                return minecraft.getSingleplayerServer().getWorldData().getLevelName();
            }
            if (minecraft.getCurrentServer() != null) {
                return minecraft.getCurrentServer().name;
            }
        } catch (Throwable ignored) {
            // The world can disappear while a capture is being prepared.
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
        try {
            Minecraft minecraft = Minecraft.getInstance();
            Component link = Component.literal(file.getFileName().toString())
                    .withStyle(ChatFormatting.UNDERLINE)
                    .withStyle(style -> style.withClickEvent(new ClickEvent.OpenFile(file)));
            minecraft.gui.hud.getChat().addClientSystemMessage(
                    Component.translatable(copied ? "neoshot.message.saved_and_copied" : "neoshot.message.saved", link));
        } catch (Throwable throwable) {
            LOGGER.warn("Could not show the screenshot chat message", throwable);
        }
    }

    public static void sendMessage(Component message) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            Runnable task = () -> minecraft.gui.hud.getChat().addClientSystemMessage(message);
            if (minecraft.isSameThread()) {
                task.run();
            } else {
                minecraft.execute(task);
            }
        } catch (Throwable throwable) {
            LOGGER.warn("Could not show a Neoshot message", throwable);
        }
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("neoshot")
                .executes(context -> {
                    context.getSource().sendSuccess(() -> Component.translatable("neoshot.command.help"), false);
                    return 1;
                })
                .then(Commands.literal("capture").executes(context ->
                        requestCapture(true) ? 1 : 0))
                .then(Commands.literal("folder").executes(context -> {
                    if (openScreenshotsFolder()) {
                        context.getSource().sendSuccess(() -> Component.translatable("neoshot.command.folder_opened"), false);
                        return 1;
                    }
                    return 0;
                })));
    }

    static final class Job {
        final NeoshotConfig config;
        final Path targetFile;
        final int targetWidth;
        final int targetHeight;
        final int originalFramebufferWidth;
        final int originalFramebufferHeight;
        final int originalGuiScale;
        final int originalGuiWidth;
        final int originalGuiHeight;
        final int originalScreenWidth;
        final int originalScreenHeight;
        final boolean originalHideGui;
        final int originalPhysicalWidth;
        final int originalPhysicalHeight;
        int guiScale = 1;
        int guiWidth;
        int guiHeight;
        int framesRendered;
        boolean hudToggled;

        Job(NeoshotConfig config, Path targetFile, int targetWidth, int targetHeight,
            int originalFramebufferWidth, int originalFramebufferHeight, int originalGuiScale,
            int originalGuiWidth, int originalGuiHeight, int originalScreenWidth, int originalScreenHeight,
            boolean originalHideGui, int originalPhysicalWidth, int originalPhysicalHeight) {
            this.config = config;
            this.targetFile = targetFile;
            this.targetWidth = targetWidth;
            this.targetHeight = targetHeight;
            this.originalFramebufferWidth = originalFramebufferWidth;
            this.originalFramebufferHeight = originalFramebufferHeight;
            this.originalGuiScale = originalGuiScale;
            this.originalGuiWidth = originalGuiWidth;
            this.originalGuiHeight = originalGuiHeight;
            this.originalScreenWidth = originalScreenWidth;
            this.originalScreenHeight = originalScreenHeight;
            this.originalHideGui = originalHideGui;
            this.originalPhysicalWidth = originalPhysicalWidth;
            this.originalPhysicalHeight = originalPhysicalHeight;
        }

        boolean frameFinished() {
            framesRendered++;
            return framesRendered >= config.delayFrames;
        }
    }
}
