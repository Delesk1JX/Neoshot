package dev.delesk1jx.neoshot;

/** How the width and height of a capture are chosen. */
public enum ResolutionMode {
    /** Use {@link NeoshotConfig#width} and {@link NeoshotConfig#height}. */
    CUSTOM(0, 0),
    /** Multiply the current framebuffer size by {@link NeoshotConfig#windowScale}. */
    WINDOW_SCALE(0, 0),
    /** 3840x2160. */
    UHD_4K(3840, 2160),
    /** 7680x4320. */
    UHD_8K(7680, 4320),
    /** 3440x1440. */
    ULTRAWIDE(3440, 1440);

    private final int width;
    private final int height;

    ResolutionMode(int width, int height) {
        this.width = width;
        this.height = height;
    }

    public boolean isFixedPreset() {
        return width > 0 && height > 0;
    }

    public int presetWidth() {
        return width;
    }

    public int presetHeight() {
        return height;
    }
}
