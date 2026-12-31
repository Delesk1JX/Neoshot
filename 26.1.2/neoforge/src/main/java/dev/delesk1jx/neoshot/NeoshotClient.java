package dev.delesk1jx.neoshot;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Client logic for the 26.1.2 build. Captures render into a larger main target while the window reports capture dimensions. */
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
        if (activeJob != null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();
        NeoshotConfig snapshot = config.copy();
        int maxTexture = maxTextureSize();
        int targetWidth;
        int targetHeight;
        try {
            int[] resolved = CaptureResolution.resolve(snapshot, window.getWidth(), window.getHeight(), maxTexture);
            targetWidth = resolved[0];
            targetHeight = resolved[1];
        } catch (CaptureResolution.InvalidResolutionException exception) {
            LOGGER.warn("Capture request rejected: {}", exception.getMessage());
            if (exception.reason() == CaptureResolution.Reason.TOO_MANY_PIXELS) {
                sendMessage(Component.translatable("neoshot.message.too_many_pixels",
                        exception.requestedWidth(), exception.requestedHeight(), CaptureResolution.MAX_MEGAPIXELS).withStyle(ChatFormatting.RED));
            } else {
                sendMessage(Component.translatable("neoshot.message.bad_resolution",
                        exception.requestedWidth(), exception.requestedHeight(), exception.limit()).withStyle(ChatFormatting.RED));
            }
            return;
        }

        Path file = null;
        if (snapshot.saveFile) {
            try {
                Path directory = minecraft.gameDirectory.toPath().resolve(Screenshot.SCREENSHOT_DIR);
                Files.createDirectories(directory);
                String timestamp = ScreenshotNames.timestamp(LocalDateTime.now());
                String prefix = ScreenshotNames.expand(snapshot.filenamePattern, timestamp, currentWorldName(minecraft));
                file = ScreenshotNames.uniquePath(directory, prefix, snapshot.format);
            } catch (Exception exception) {
                LOGGER.error("Could not prepare the screenshot folder", exception);
                sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(exception.getMessage())).withStyle(ChatFormatting.RED));
                return;
            }
        }

        Job job = new Job(snapshot, file, targetWidth, targetHeight,
                window.getWidth(), window.getHeight(), window.getGuiScale(),
                window.getGuiScaledWidth(), window.getGuiScaledHeight(),
                window.getScreenWidth(), window.getScreenHeight(), minecraft.options.hideGui);

        float ratio = Math.min((float) targetWidth / (float) job.originalFramebufferWidth,
                (float) targetHeight / (float) job.originalFramebufferHeight);
        job.guiScale = snapshot.disableGuiScaling
                ? Math.max(1, job.originalGuiScale)
                : Math.max(1, Math.round(job.originalGuiScale * ratio));
        job.guiWidth = (int) Math.ceil((double) targetWidth / job.guiScale);
        job.guiHeight = (int) Math.ceil((double) targetHeight / job.guiScale);

        activeJob = job;
        try {
            if (snapshot.hideHud) {
                minecraft.options.hideGui = true;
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
        Job job = activeJob;
        if (job == null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();
        int[] physicalSize = physicalFramebuffer(window);
        boolean known = physicalSize[0] > 0 && physicalSize[1] > 0;
        if (!known || physicalSize[0] != job.originalFramebufferWidth || physicalSize[1] != job.originalFramebufferHeight) {
            int restoreWidth = known ? physicalSize[0] : job.originalFramebufferWidth;
            int restoreHeight = known ? physicalSize[1] : job.originalFramebufferHeight;
            restore(minecraft, job, restoreWidth, restoreHeight);
            LOGGER.warn("Capture cancelled because the physical window size changed from {}x{} to {}x{}",
                    job.originalFramebufferWidth, job.originalFramebufferHeight, restoreWidth, restoreHeight);
            sendMessage(Component.translatable("neoshot.message.capture_failed", "the window size changed").withStyle(ChatFormatting.RED));
            return;
        }

        if (!job.frameFinished()) {
            return;
        }

        try {
            RenderTarget target = minecraft.getMainRenderTarget();
            Screenshot.takeScreenshot(target, image -> handleImage(job, image));
        } catch (Throwable throwable) {
            restore(minecraft, job, job.originalFramebufferWidth, job.originalFramebufferHeight);
            LOGGER.error("Could not grab the Neoshot frame", throwable);
            sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(throwable.getMessage())).withStyle(ChatFormatting.RED));
            return;
        }

        restore(minecraft, job, job.originalFramebufferWidth, job.originalFramebufferHeight);
    }

    private static void restore(Minecraft minecraft, Job job) {
        restore(minecraft, job, job.originalFramebufferWidth, job.originalFramebufferHeight);
    }

    private static void restore(Minecraft minecraft, Job job, int width, int height) {
        activeJob = null;
        minecraft.options.hideGui = job.originalHideGui;
        minecraft.resizeGui();
        minecraft.gameRenderer.resize(width, height);
    }

    /** Queries the real GLFW framebuffer size, ignoring the temporary capture dimensions. */
    private static int[] physicalFramebuffer(Window window) {
        try {
            IntBuffer width = BufferUtils.createIntBuffer(1);
            IntBuffer height = BufferUtils.createIntBuffer(1);
            GLFW.glfwGetFramebufferSize(window.handle(), width, height);
            return new int[]{width.get(0), height.get(0)};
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

            if (!job.config.saveFile || job.targetFile == null) {
                image.close();
                closedHere = true;
                return;
            }

            handedOff = true;
            FileFormat format = job.config.format;
            Path file = job.targetFile;
            Minecraft minecraft = Minecraft.getInstance();
            IO.execute(() -> {
                try {
                    ImageWriter.write(image, file, format);
                } catch (Throwable writeFailure) {
                    LOGGER.error("Could not write Neoshot screenshot to {}", file, writeFailure);
                    minecraft.execute(() -> sendMessage(Component.translatable("neoshot.message.save_failed",
                            String.valueOf(writeFailure.getMessage())).withStyle(ChatFormatting.RED)));
                    return;
                } finally {
                    image.close();
                }

                minecraft.execute(() -> {
                    if (platform != null) {
                        try {
                            platform.onFileSaved(file);
                        } catch (Throwable listenerFailure) {
                            LOGGER.error("A Neoshot save listener failed", listenerFailure);
                        }
                    }
                    sendSavedMessage(file);
                });
            });
        } finally {
            if (!handedOff && !closedHere) {
                image.close();
            }
        }
    }

    private static int maxTextureSize() {
        try {
            int limit = RenderSystem.getDevice().getMaxTextureSize();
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

    private static void sendSavedMessage(Path file) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            Component link = Component.literal(file.getFileName().toString())
                    .withStyle(ChatFormatting.UNDERLINE)
                    .withStyle(style -> style.withClickEvent(new ClickEvent.OpenFile(file)));
            minecraft.gui.getChat().addClientSystemMessage(Component.translatable("neoshot.message.saved", link));
        } catch (Throwable throwable) {
            LOGGER.warn("Could not show the screenshot chat message", throwable);
        }
    }

    public static void sendMessage(Component message) {
        try {
            Minecraft minecraft = Minecraft.getInstance();
            Runnable task = () -> minecraft.gui.getChat().addClientSystemMessage(message);
            if (minecraft.isSameThread()) {
                task.run();
            } else {
                minecraft.execute(task);
            }
        } catch (Throwable throwable) {
            LOGGER.warn("Could not show a Neoshot message", throwable);
        }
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
        int guiScale = 1;
        int guiWidth;
        int guiHeight;
        int framesRendered;

        Job(NeoshotConfig config, Path targetFile, int targetWidth, int targetHeight,
            int originalFramebufferWidth, int originalFramebufferHeight, int originalGuiScale,
            int originalGuiWidth, int originalGuiHeight, int originalScreenWidth, int originalScreenHeight,
            boolean originalHideGui) {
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
        }

        boolean frameFinished() {
            framesRendered++;
            return framesRendered >= config.delayFrames;
        }
    }
}
