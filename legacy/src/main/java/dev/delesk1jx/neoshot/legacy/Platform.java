package dev.delesk1jx.neoshot.legacy;

import com.mojang.blaze3d.platform.NativeImage;
import dev.delesk1jx.neoshot.NeoshotConfig;

import java.nio.file.Path;

/** Loader side hooks used by the shared 1.20.1/1.21.1 client implementation. */
public interface Platform {
    /** Fired on the render thread right after an image has been grabbed, before it is saved. */
    void onImageCaptured(NativeImage image, Path target, NeoshotConfig config);

    /** Fired on the client thread after a capture has been written to disk. */
    void onFileSaved(Path file);
}
