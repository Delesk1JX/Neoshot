package dev.delesk1jx.neoshot.legacy;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import dev.delesk1jx.neoshot.CaptureResolution;
import dev.delesk1jx.neoshot.ConfigStore;
import dev.delesk1jx.neoshot.FileFormat;
import dev.delesk1jx.neoshot.NeoshotConfig;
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

import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;

/** Shared client logic for the 1.20.1 Forge and 1.21.1 NeoForge builds. */
public final class NeoshotLegacy {
    public static final String MOD_ID = "neoshot";
    private static final Logger LOGGER = LoggerFactory.getLogger("neoshot");
    private static final ExecutorService IO = Executors.newSingleThreadExecutor(new ThreadFactory() {
        @Override
        public Thread newThread(Runnable runnable) {
            Thread thread = new Thread(runnable, "Neoshot screenshot writer");
            thread.setDaemon(true);
            return thread;
        }
    });

    private static volatile NeoshotConfig config = NeoshotConfig.defaults();
    private static ConfigStore configStore;
    private static Platform platform;
    private static KeyMapping captureKey;
    private static LegacyCaptureTask activeTask;
    private static volatile boolean capturing;

    private NeoshotLegacy() {
    }

    /** Called once from the client-only loader bootstrap. */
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
        if (activeTask != null) {
            return;
        }

        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();
        NeoshotConfig snapshot = config.copy();
        int maxTextureSize = currentMaxTextureSize();
        int targetWidth;
        int targetHeight;
        try {
            int[] resolved = CaptureResolution.resolve(snapshot, window.getWidth(), window.getHeight(), maxTextureSize);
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
                sendMessage(Component.translatable("neoshot.message.capture_failed", exception.getMessage()).withStyle(ChatFormatting.RED));
                return;
            }
        }

        int originalGuiScale = Math.max(1, (int) Math.round(window.getGuiScale()));
        LegacyCaptureTask task = new LegacyCaptureTask(snapshot, file, targetWidth, targetHeight,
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
            LOGGER.info("Starting {}x{} capture (window was {}x{})", targetWidth, targetHeight,
                    task.originalWidth, task.originalHeight);
        } catch (Throwable throwable) {
            activeTask = null;
            capturing = false;
            restoreWindow(minecraft, task, task.originalWidth, task.originalHeight, false);
            LOGGER.error("Could not start a Neoshot capture", throwable);
            sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(throwable.getMessage())).withStyle(ChatFormatting.RED));
        }
    }

    /** Called from the Minecraft mixin after GameRenderer.render() on every frame. */
    public static void afterRender() {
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
            restoreWindow(minecraft, task, restoreWidth, restoreHeight, true);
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
        } catch (Throwable throwable) {
            failure = throwable;
        }

        activeTask = null;
        capturing = false;
        restoreWindow(minecraft, task, task.originalWidth, task.originalHeight, true);

        if (failure != null) {
            LOGGER.error("Could not grab the Neoshot frame", failure);
            sendMessage(Component.translatable("neoshot.message.capture_failed", String.valueOf(failure.getMessage())).withStyle(ChatFormatting.RED));
            return;
        }

        handleImage(minecraft, task, image);
    }

    private static void handleImage(Minecraft minecraft, LegacyCaptureTask task, NativeImage image) {
        boolean handedOff = false;
        boolean closedHere = false;
        try {
            if (platform != null) {
                try {
                    platform.onImageCaptured(image, task.targetFile, task.config.copy());
                } catch (Throwable listenerFailure) {
                    LOGGER.error("A Neoshot capture listener failed", listenerFailure);
                }
            }

            if (!task.config.saveFile || task.targetFile == null) {
                image.close();
                closedHere = true;
                return;
            }

            handedOff = true;
            FileFormat format = task.config.format;
            Path file = task.targetFile;
            IO.execute(() -> {
                try {
                    NativeImageWriter.write(image, file, format);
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
        } catch (Throwable throwable) {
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
        } catch (Throwable throwable) {
            LOGGER.warn("Could not query the OpenGL texture limit", throwable);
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
            // The world or connection can disappear while a capture is being prepared.
        }
        return "no_world";
    }

    private static void sendSavedMessage(Path file) {
        Minecraft minecraft = Minecraft.getInstance();
        Component link = Component.literal(file.getFileName().toString())
                .withStyle(ChatFormatting.UNDERLINE)
                .withStyle(style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_FILE, file.toAbsolutePath().toString())));
        Component message = Component.translatable("neoshot.message.saved", link);
        try {
            minecraft.gui.getChat().addMessage(message);
        } catch (Throwable throwable) {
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
        } catch (Throwable throwable) {
            LOGGER.warn("Could not show a Neoshot message", throwable);
        }
    }
}
