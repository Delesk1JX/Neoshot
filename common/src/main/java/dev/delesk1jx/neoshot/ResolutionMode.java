package dev.delesk1jx.neoshot;

/** How the width and height of a capture are chosen. */
public enum ResolutionMode {
    /** Use {@link NeoshotConfig#width} and {@link NeoshotConfig#height}. */
    CUSTOM,
    /** Multiply the current framebuffer size by {@link NeoshotConfig#windowScale}. */
    WINDOW_SCALE
}
