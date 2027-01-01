package dev.delesk1jx.neoshot;

import java.util.Locale;

/** Resolves and formats live capture estimates for the settings preview. */
public final class CapturePreview {
    private CapturePreview() {
    }

    public static final class Result {
        public final boolean valid;
        public final int width;
        public final int height;
        public final CaptureResolution.Reason reason;
        public final int requestedWidth;
        public final int requestedHeight;
        public final int limit;

        private Result(int width, int height) {
            this.valid = true;
            this.width = width;
            this.height = height;
            this.reason = null;
            this.requestedWidth = width;
            this.requestedHeight = height;
            this.limit = 0;
        }

        private Result(CaptureResolution.InvalidResolutionException error) {
            this.valid = false;
            this.width = error.requestedWidth();
            this.height = error.requestedHeight();
            this.reason = error.reason();
            this.requestedWidth = error.requestedWidth();
            this.requestedHeight = error.requestedHeight();
            this.limit = error.limit();
        }
    }

    public static Result resolve(NeoshotConfig config, int windowWidth, int windowHeight, int maxTextureSize) {
        try {
            int[] size = CaptureResolution.resolve(config, windowWidth, windowHeight, maxTextureSize);
            return new Result(size[0], size[1]);
        } catch (CaptureResolution.InvalidResolutionException exception) {
            return new Result(exception);
        }
    }

    public static String megapixels(int width, int height) {
        return String.format(Locale.ROOT, "%.1f", (double) width * (double) height / 1_000_000.0);
    }

    public static String mebibytes(int width, int height) {
        return String.format(Locale.ROOT, "%.1f", (double) width * (double) height * 4.0 / (1024.0 * 1024.0));
    }
}
