package dev.delesk1jx.neoshot;

/** Resolves the configured resolution against the current window and GPU limits. */
public final class CaptureResolution {
    private CaptureResolution() {
    }

    public static final class InvalidResolutionException extends Exception {
        private final int requestedWidth;
        private final int requestedHeight;
        private final int limit;

        public InvalidResolutionException(String message, int requestedWidth, int requestedHeight, int limit) {
            super(message);
            this.requestedWidth = requestedWidth;
            this.requestedHeight = requestedHeight;
            this.limit = limit;
        }

        public int requestedWidth() {
            return requestedWidth;
        }

        public int requestedHeight() {
            return requestedHeight;
        }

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
        } else {
            width = config.width;
            height = config.height;
        }

        int limit = Math.max(1, Math.min(NeoshotConfig.MAX_DIMENSION, maxTextureSize));
        if (width < 1 || height < 1) {
            throw new InvalidResolutionException("Screenshot size must be at least 1x1", width, height, limit);
        }
        if (width > limit || height > limit) {
            throw new InvalidResolutionException(
                    "Screenshot size " + width + "x" + height + " exceeds the GPU limit of " + limit + " pixels per side",
                    width, height, limit);
        }
        return new int[]{width, height};
    }
}
