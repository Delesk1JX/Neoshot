package dev.delesk1jx.neoshot;

/** Plain configuration model. The platform modules pass a copy to the settings screen. */
public final class NeoshotConfig {
    public static final String DEFAULT_FILENAME_PATTERN = "neoshot_%time%";
    public static final int DEFAULT_WIDTH = 3840;
    public static final int DEFAULT_HEIGHT = 2160;
    public static final int DEFAULT_WINDOW_SCALE = 2;
    public static final int DEFAULT_DELAY_FRAMES = 3;
    public static final int MIN_DELAY_FRAMES = 3;
    public static final int MAX_DELAY_FRAMES = 200;
    public static final int MIN_WINDOW_SCALE = 1;
    public static final int MAX_WINDOW_SCALE = 4;
    public static final int MAX_DIMENSION = 65535;

    public String filenamePattern = DEFAULT_FILENAME_PATTERN;
    public boolean overrideScreenshotKey = false;
    public boolean hideHud = false;
    public boolean saveFile = true;
    public boolean disableGuiScaling = false;
    public ResolutionMode resolutionMode = ResolutionMode.CUSTOM;
    public int width = DEFAULT_WIDTH;
    public int height = DEFAULT_HEIGHT;
    public int windowScale = DEFAULT_WINDOW_SCALE;
    public int delayFrames = DEFAULT_DELAY_FRAMES;
    public FileFormat format = FileFormat.PNG;

    public static NeoshotConfig defaults() {
        return new NeoshotConfig();
    }

    public NeoshotConfig copy() {
        NeoshotConfig copy = new NeoshotConfig();
        copy.filenamePattern = this.filenamePattern;
        copy.overrideScreenshotKey = this.overrideScreenshotKey;
        copy.hideHud = this.hideHud;
        copy.saveFile = this.saveFile;
        copy.disableGuiScaling = this.disableGuiScaling;
        copy.resolutionMode = this.resolutionMode;
        copy.width = this.width;
        copy.height = this.height;
        copy.windowScale = this.windowScale;
        copy.delayFrames = this.delayFrames;
        copy.format = this.format;
        return copy;
    }

    /**
     * Repairs values that cannot be used, without touching the GPU-dependent upper bound.
     * The actual texture limit is checked when a capture starts.
     */
    public NeoshotConfig normalized() {
        NeoshotConfig result = copy();

        if (result.filenamePattern == null || result.filenamePattern.isBlank()) {
            result.filenamePattern = DEFAULT_FILENAME_PATTERN;
        }
        if (result.resolutionMode == null) {
            result.resolutionMode = ResolutionMode.CUSTOM;
        }
        result.width = clamp(result.width, 1, MAX_DIMENSION);
        result.height = clamp(result.height, 1, MAX_DIMENSION);
        result.windowScale = clamp(result.windowScale, MIN_WINDOW_SCALE, MAX_WINDOW_SCALE);
        result.delayFrames = clamp(result.delayFrames, MIN_DELAY_FRAMES, MAX_DELAY_FRAMES);
        if (result.format == null) {
            result.format = FileFormat.PNG;
        }
        return result;
    }

    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
