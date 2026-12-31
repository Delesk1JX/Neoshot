package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptureResolutionTest {
    @Test
    void customSizeIsUsedAsIs() throws Exception {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 7680;
        config.height = 4320;

        assertArrayEquals(new int[]{7680, 4320}, CaptureResolution.resolve(config, 1920, 1080, 16384));
    }

    @Test
    void fixedPresetsIgnoreCustomSizeAndWindow() throws Exception {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.resolutionMode = ResolutionMode.UHD_4K;
        config.width = 100;
        config.height = 100;
        assertArrayEquals(new int[]{3840, 2160}, CaptureResolution.resolve(config, 1920, 1080, 16384));

        config.resolutionMode = ResolutionMode.UHD_8K;
        assertArrayEquals(new int[]{7680, 4320}, CaptureResolution.resolve(config, 800, 600, 16384));

        config.resolutionMode = ResolutionMode.ULTRAWIDE;
        assertArrayEquals(new int[]{3440, 1440}, CaptureResolution.resolve(config, 800, 600, 16384));
    }

    @Test
    void windowScaleMultipliesFramebufferSize() throws Exception {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.resolutionMode = ResolutionMode.WINDOW_SCALE;
        config.windowScale = 3;

        assertArrayEquals(new int[]{5760, 3240}, CaptureResolution.resolve(config, 1920, 1080, 16384));
    }

    @Test
    void acceptsExactlyTheTotalPixelLimit() throws Exception {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 8192;
        config.height = 8192;

        assertArrayEquals(new int[]{8192, 8192}, CaptureResolution.resolve(config, 1920, 1080, 16384));
        assertEquals(67_108_864L, CaptureResolution.MAX_PIXELS);
    }

    @Test
    void rejectsSizesAboveGpuLimit() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 20000;
        config.height = 20000;

        CaptureResolution.InvalidResolutionException error = assertThrows(
                CaptureResolution.InvalidResolutionException.class,
                () -> CaptureResolution.resolve(config, 1920, 1080, 16384));
        assertEquals(CaptureResolution.Reason.SIDE_TOO_LARGE, error.reason());
        assertTrue(error.getMessage().contains("16384"));
        assertTrue(error.getMessage().contains("20000x20000"));
    }

    @Test
    void rejectsSizesAboveHardLimit() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 70000;

        CaptureResolution.InvalidResolutionException error = assertThrows(CaptureResolution.InvalidResolutionException.class,
                () -> CaptureResolution.resolve(config, 1920, 1080, Integer.MAX_VALUE));
        assertEquals(CaptureResolution.Reason.SIDE_TOO_LARGE, error.reason());
    }

    @Test
    void rejectsSizesAboveTotalPixelLimit() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 8192;
        config.height = 8193;

        CaptureResolution.InvalidResolutionException error = assertThrows(CaptureResolution.InvalidResolutionException.class,
                () -> CaptureResolution.resolve(config, 1920, 1080, 16384));
        assertEquals(CaptureResolution.Reason.TOO_MANY_PIXELS, error.reason());
        assertTrue(error.getMessage().contains("64 megapixels"));
    }

    @Test
    void rejectsLargeSquareThatFitsPerSideLimit() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 16384;
        config.height = 16384;

        CaptureResolution.InvalidResolutionException error = assertThrows(CaptureResolution.InvalidResolutionException.class,
                () -> CaptureResolution.resolve(config, 1920, 1080, 16384));
        assertEquals(CaptureResolution.Reason.TOO_MANY_PIXELS, error.reason());
    }

    @Test
    void rejectsOverflowingPixelProduct() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 65535;
        config.height = 65535;

        CaptureResolution.InvalidResolutionException error = assertThrows(CaptureResolution.InvalidResolutionException.class,
                () -> CaptureResolution.resolve(config, 1920, 1080, Integer.MAX_VALUE));
        assertEquals(CaptureResolution.Reason.TOO_MANY_PIXELS, error.reason());
    }
}
