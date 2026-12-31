package dev.delesk1jx.neoshot.api;

import com.mojang.blaze3d.platform.NativeImage;
import dev.delesk1jx.neoshot.NeoshotConfig;
import net.minecraftforge.eventbus.api.Event;

import java.nio.file.Path;

/**
 * Fired on the client thread after a frame has been captured, before it is encoded.
 * The listener must not close the image; Neoshot closes it after the optional save.
 */
public class ScreenshotCapturedEvent extends Event {
    private final NativeImage image;
    private final Path plannedFile;
    private final NeoshotConfig config;

    public ScreenshotCapturedEvent(NativeImage image, Path plannedFile, NeoshotConfig config) {
        this.image = image;
        this.plannedFile = plannedFile;
        this.config = config;
    }

    public NativeImage image() {
        return image;
    }

    /** May be null when saving has been disabled in the configuration. */
    public Path plannedFile() {
        return plannedFile;
    }

    public NeoshotConfig config() {
        return config;
    }
}
