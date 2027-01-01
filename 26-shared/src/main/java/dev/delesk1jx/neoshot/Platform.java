package dev.delesk1jx.neoshot;

import com.mojang.blaze3d.platform.NativeImage;

import java.nio.file.Path;

/** Loader side hooks used by the client implementation. */
public interface Platform {
    /** Fired on the client thread after an image has been grabbed, before it is saved. */
    void onImageCaptured(NativeImage image, Path target, NeoshotConfig config);

    /** Fired on the client thread after a capture has been written to disk. */
    void onFileSaved(Path file);
}
