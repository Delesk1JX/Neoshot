package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AspectRatiosTest {
    @Test
    void computesHeightForFixedRatios() {
        assertEquals(2880, AspectRatios.heightFor(AspectRatioMode.RATIO_4_3, 3840, 1920, 1080, 65535));
        assertEquals(2160, AspectRatios.heightFor(AspectRatioMode.RATIO_16_9, 3840, 1920, 1080, 65535));
        assertEquals(2400, AspectRatios.heightFor(AspectRatioMode.RATIO_16_10, 3840, 1920, 1080, 65535));
        assertEquals(3840, AspectRatios.heightFor(AspectRatioMode.RATIO_1_1, 3840, 1920, 1080, 65535));
        assertEquals(1646, AspectRatios.heightFor(AspectRatioMode.RATIO_21_9, 3840, 1920, 1080, 65535));
    }

    @Test
    void computesWidthForFixedRatios() {
        assertEquals(2880, AspectRatios.widthFor(AspectRatioMode.RATIO_4_3, 2160, 1920, 1080, 65535));
        assertEquals(3840, AspectRatios.widthFor(AspectRatioMode.RATIO_16_9, 2160, 1920, 1080, 65535));
        assertEquals(1215, AspectRatios.widthFor(AspectRatioMode.RATIO_9_16, 2160, 1920, 1080, 65535));
    }

    @Test
    void windowRatioUsesFramebufferSize() {
        assertEquals(1080, AspectRatios.heightFor(AspectRatioMode.WINDOW, 1920, 2560, 1440, 65535));
        assertEquals(2560, AspectRatios.widthFor(AspectRatioMode.WINDOW, 1440, 2560, 1440, 65535));
    }

    @Test
    void clampsResultToValidRange() {
        assertEquals(1, AspectRatios.heightFor(AspectRatioMode.RATIO_32_9, 1, 1920, 1080, 65535));
        assertEquals(5000, AspectRatios.widthFor(AspectRatioMode.RATIO_9_16, 16384, 1920, 1080, 5000));
    }

    @Test
    void offModeReturnsInputDimension() {
        assertEquals(3840, AspectRatios.heightFor(AspectRatioMode.OFF, 3840, 1920, 1080, 65535));
        assertEquals(2160, AspectRatios.widthFor(AspectRatioMode.OFF, 2160, 1920, 1080, 65535));
    }
}
