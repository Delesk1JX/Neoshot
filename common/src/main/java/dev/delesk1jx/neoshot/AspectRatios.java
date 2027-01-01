package dev.delesk1jx.neoshot;

/** Pure aspect-ratio math shared by the settings UI and its tests. */
public final class AspectRatios {
    private AspectRatios() {
    }

    public static int heightFor(AspectRatioMode mode, int width, int windowWidth, int windowHeight, int maxDimension) {
        if (mode == null || mode == AspectRatioMode.OFF) {
            return clamp(width, maxDimension);
        }
        double[] ratio = ratio(mode, windowWidth, windowHeight);
        double height = (double) width * ratio[1] / ratio[0];
        return clamp((int) Math.round(height), maxDimension);
    }

    public static int widthFor(AspectRatioMode mode, int height, int windowWidth, int windowHeight, int maxDimension) {
        if (mode == null || mode == AspectRatioMode.OFF) {
            return clamp(height, maxDimension);
        }
        double[] ratio = ratio(mode, windowWidth, windowHeight);
        double width = (double) height * ratio[0] / ratio[1];
        return clamp((int) Math.round(width), maxDimension);
    }

    private static double[] ratio(AspectRatioMode mode, int windowWidth, int windowHeight) {
        if (mode == AspectRatioMode.WINDOW) {
            if (windowWidth > 0 && windowHeight > 0) {
                return new double[]{windowWidth, windowHeight};
            }
            return new double[]{16, 9};
        }
        return new double[]{mode.widthUnits(), mode.heightUnits()};
    }

    private static int clamp(int value, int maxDimension) {
        int limit = Math.max(1, maxDimension);
        return Math.max(1, Math.min(limit, value));
    }
}
