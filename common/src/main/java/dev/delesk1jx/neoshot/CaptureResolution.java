package dev.delesk1jx.neoshot;

/** Resolves the configured resolution against the current window and GPU limits. */
public final class CaptureResolution {
    /** Safety limit for the total number of pixels in one capture. */
    public static final int MAX_MEGAPIXELS = 64;
    public static final long MAX_PIXELS = MAX_MEGAPIXELS * 1024L * 1024L;

    private CaptureResolution() {
    }

    public enum Reason {
        TOO_SMALL,
        SIDE_TOO_LARGE,
        TOO_MANY_PIXELS
    }

    public static final class InvalidResolutionException extends Exception {
        private final Reason reason;
        private final int requestedWidth;
        private final int requestedHeight;
        private final int limit;

        public InvalidResolutionException(Reason reason, String message, int requestedWidth, int requestedHeight, int limit) {
            super(message);
            this.reason = reason;
            this.requestedWidth = requestedWidth;
            this.requestedHeight = requestedHeight;
            this.limit = limit;
        }

        public Reason reason() {
            return reason;
        }

        public int requestedWidth() {
            return requestedWidth;
        }

        public int requestedHeight() {
            return requestedHeight;
        }

        /** The per-side texture limit. */
        public int limit() {
            return limit;
        }
    }

    /**
     * @param windowWidth  framebuffer width of the current window
     * @param windowHeight framebuffer height of the current window
     * @param maxTextureSize GPU texture limit
     */
    public static int[] resolve(NeoshotConfig config, int windowWidth, int windowHeight, int maxTextureSize)
            throws InvalidResolutionException {
        int width;
        int height;

        if (config.resolutionMode == ResolutionMode.WINDOW_SCALE) {
            long scaledWidth = (long) windowWidth * config.windowScale;
            long scaledHeight = (long) windowHeight * config.windowScale;
            width = (int) Math.min(Integer.MAX_VALUE, scaledWidth);
            height = (int) Math.min(Integer.MAX_VALUE, scaledHeight);
        } else if (config.resolutionMode != null && config.resolutionMode.isFixedPreset()) {
            width = config.resolutionMode.presetWidth();
            height = config.resolutionMode.presetHeight();
        } else {
            width = config.width;
            height = config.height;
        }

        int limit = Math.max(1, Math.min(NeoshotConfig.MAX_DIMENSION, maxTextureSize));
        if (width < 1 || height < 1) {
            throw new InvalidResolutionException(Reason.TOO_SMALL,
                    "Screenshot size must be at least 1x1", width, height, limit);
        }
        if (width > limit || height > limit) {
            throw new InvalidResolutionException(Reason.SIDE_TOO_LARGE,
                    "Screenshot size " + width + "x" + height + " exceeds the GPU limit of " + limit + " pixels per side",
                    width, height, limit);
        }
        long pixels = (long) width * (long) height;
        if (pixels > MAX_PIXELS) {
            throw new InvalidResolutionException(Reason.TOO_MANY_PIXELS,
                    "Screenshot size " + width + "x" + height + " has " + pixels + " pixels, exceeding the limit of "
                            + MAX_PIXELS + " (" + MAX_MEGAPIXELS + " megapixels)",
                    width, height, limit);
        }
        return new int[]{width, height};
    }
}
