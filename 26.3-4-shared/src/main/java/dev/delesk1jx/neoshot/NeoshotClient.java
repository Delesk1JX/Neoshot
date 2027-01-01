package dev.delesk1jx.neoshot;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.concurrent.TimeUnit;

/** Client logic for the 26.3 and 26.4 builds. The window framebuffer size drives the renderer's capture-sized targets. */
public final class NeoshotClient {
    public static final String MOD_ID = "neoshot";
    private static final Logger LOGGER = LoggerFactory.getLogger("neoshot");
    private static final CaptureQueue IO = new CaptureQueue("Neoshot screenshot writer");

    private static volatile NeoshotConfig config = NeoshotConfig.defaults();
    private static ConfigStore configStore;
    private static Platform platform;
    private static KeyMapping captureKey;
    private static volatile Job activeJob;
    private static Countdown countdown;
    private static int lastCountdownSecond;
    private static int captureCounter;
    private static long lastCountdownNanos;

    private NeoshotClient() {
    }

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
        return requestCapture(reportBusy, null);
    }

    /** Optional countdown override is used only for this request and does not change the saved config. */
    public static boolean requestCapture(boolean reportBusy, Integer countdownOverride) {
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
            Minecraft.getInstance().gui.hud.setOverlayMessage(Component.empty(), false);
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
                sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(exception.getMessage())).withStyle(ChatFormatting.RED));
                return false;
            }
        }

        int[] physicalSize = queryRawFramebuffer(window);
        int physicalWidth = physicalSize[0] > 0 ? physicalSize[0] : window.getWidth();
        int physicalHeight = physicalSize[1] > 0 ? physicalSize[1] : window.getHeight();
        Job job = new Job(snapshot, file, reservation, targetWidth, targetHeight,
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
            captureCounter = nextCounter;
            LOGGER.info("Starting {}x{} capture (window was {}x{})", targetWidth, targetHeight,
                    job.originalFramebufferWidth, job.originalFramebufferHeight);
            return true;
        } catch (RuntimeException | Error throwable) {
            try {
                restore(minecraft, job);
            } finally {
                cancelReservation(job);
            }
            if (throwable instanceof Error error) {
                throw error;
            }
            LOGGER.error("Could not start a Neoshot capture", throwable);
            sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(throwable.getMessage())).withStyle(ChatFormatting.RED));
            return false;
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
                } catch (RuntimeException throwable) {
                    LOGGER.warn("Could not compute the restored framebuffer size", throwable);
                }
            }
            try {
                restore(minecraft, job, restoreWidth, restoreHeight);
            } finally {
                cancelReservation(job);
            }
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
        } catch (RuntimeException | Error throwable) {
            try {
                restore(minecraft, job, job.originalFramebufferWidth, job.originalFramebufferHeight);
            } finally {
                cancelReservation(job);
            }
            if (throwable instanceof Error error) {
                throw error;
            }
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
        if (Minecraft.getInstance().getWindow().isIconified()) {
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
        } catch (RuntimeException throwable) {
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
                } catch (RuntimeException listenerFailure) {
                    LOGGER.error("A Neoshot capture listener failed", listenerFailure);
                }
            }

            boolean save = job.config.saveFile && job.targetFile != null;
            boolean copy = job.config.copyToClipboard;
            if (!save && !copy) {
                image.close();
                closedHere = true;
                job.reservation.release();
                return;
            }

            FileFormat format = job.config.format;
            int jpegQuality = job.config.jpegQuality;
            boolean showIndicator = job.config.showSaveIndicator;
            Path file = job.targetFile;
            handedOff = IO.submit(job.reservation,
                    () -> finishImage(image, file, save, copy, format, jpegQuality, showIndicator),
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
                job.reservation.release();
                sendMessage(Component.translatable("neoshot.message.queue_full").withStyle(ChatFormatting.RED));
            }
        } finally {
            if (!handedOff && !closedHere) {
                image.close();
                deleteReservedFile(job.targetFile);
                job.reservation.release();
            }
        }
    }

    private static void finishImage(NativeImage image, Path file, boolean save, boolean copy,
                                    FileFormat format, int jpegQuality, boolean showIndicator) {
        boolean saved = false;
        Exception saveFailure = null;
        boolean copied = false;
        Exception copyFailure = null;
        try {
            if (save) {
                try {
                    ImageWriter.write(image, file, format, jpegQuality);
                    saved = true;
                } catch (Exception writeFailure) {
                    saveFailure = writeFailure;
                    deleteReservedFile(file);
                    LOGGER.error("Could not write Neoshot screenshot to {}", file, writeFailure);
                }
            }
            if (copy) {
                try {
                    int[] pixels = image.getPixels();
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
        Minecraft minecraft = Minecraft.getInstance();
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

    private static void cancelReservation(Job job) {
        try {
            deleteReservedFile(job.targetFile);
        } finally {
            job.reservation.release();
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

    private static int maxTextureSize() {
        try {
            int limit = RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSize();
            if (limit > 0) {
                return limit;
            }
        } catch (RuntimeException throwable) {
            LOGGER.warn("Could not query the GPU texture limit", throwable);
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
                dimension = minecraft.player.level().dimension().identifier().getPath();
                biome = minecraft.player.level().getBiome(minecraft.player.blockPosition()).unwrapKey()
                        .map(key -> key.identifier().getPath()).orElse("unknown");
            } else if (minecraft.level != null) {
                dimension = minecraft.level.dimension().identifier().getPath();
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
                minecraft.gui.hud.setOverlayMessage(message, false);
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
        } catch (RuntimeException throwable) {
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
        } catch (RuntimeException throwable) {
            LOGGER.warn("Could not show a Neoshot message", throwable);
        }
    }

    public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("neoshot")
                .executes(context -> {
                    context.getSource().sendSuccess(() -> Component.translatable("neoshot.command.help"), false);
                    return 1;
                })
                .then(Commands.literal("capture")
                        .executes(context -> requestCapture(true) ? 1 : 0)
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 30))
                                .executes(context -> requestCapture(true,
                                        IntegerArgumentType.getInteger(context, "seconds")) ? 1 : 0)))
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
        final CaptureQueue.Reservation reservation;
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

        Job(NeoshotConfig config, Path targetFile, CaptureQueue.Reservation reservation, int targetWidth, int targetHeight,
            int originalFramebufferWidth, int originalFramebufferHeight, int originalGuiScale,
            int originalGuiWidth, int originalGuiHeight, int originalScreenWidth, int originalScreenHeight,
            boolean originalHideGui, int originalPhysicalWidth, int originalPhysicalHeight) {
            this.config = config;
            this.targetFile = targetFile;
            this.reservation = reservation;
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
