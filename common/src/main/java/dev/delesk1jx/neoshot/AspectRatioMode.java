package dev.delesk1jx.neoshot;

/** Aspect-ratio lock for the custom capture size in the settings screen. */
public enum AspectRatioMode {
    OFF(0, 0),
    WINDOW(0, 0),
    RATIO_16_9(16, 9),
    RATIO_16_10(16, 10),
    RATIO_4_3(4, 3),
    RATIO_21_9(21, 9),
    RATIO_32_9(32, 9),
    RATIO_1_1(1, 1),
    RATIO_9_16(9, 16);

    private final int widthUnits;
    private final int heightUnits;

    AspectRatioMode(int widthUnits, int heightUnits) {
        this.widthUnits = widthUnits;
        this.heightUnits = heightUnits;
    }

    public boolean isFixedRatio() {
        return widthUnits > 0 && heightUnits > 0;
    }

    public int widthUnits() {
        return widthUnits;
    }

    public int heightUnits() {
        return heightUnits;
    }
}
