package dev.delesk1jx.neoshot.legacy;

import dev.delesk1jx.neoshot.CaptureQueue;
import dev.delesk1jx.neoshot.NeoshotConfig;

import java.nio.file.Path;

/** State of a single capture while the game renders at the temporary resolution. */
final class LegacyCaptureTask {
    final NeoshotConfig config;
    final Path targetFile;
    final CaptureQueue.Reservation reservation;
    final int targetWidth;
    final int targetHeight;
    final int originalWidth;
    final int originalHeight;
    final int originalGuiScale;
    final boolean originalHideGui;
    int framesRendered;

    LegacyCaptureTask(NeoshotConfig config, Path targetFile, CaptureQueue.Reservation reservation,
                      int targetWidth, int targetHeight, int originalWidth, int originalHeight,
                      int originalGuiScale, boolean originalHideGui) {
        this.config = config;
        this.targetFile = targetFile;
        this.reservation = reservation;
        this.targetWidth = targetWidth;
        this.targetHeight = targetHeight;
        this.originalWidth = originalWidth;
        this.originalHeight = originalHeight;
        this.originalGuiScale = originalGuiScale;
        this.originalHideGui = originalHideGui;
    }

    /** Counts a finished frame and reports whether the image should be grabbed now. */
    boolean frameFinished() {
        framesRendered++;
        return framesRendered >= config.delayFrames;
    }
}
