package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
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
    void windowScaleMultipliesFramebufferSize() throws Exception {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.resolutionMode = ResolutionMode.WINDOW_SCALE;
        config.windowScale = 3;

        assertArrayEquals(new int[]{5760, 3240}, CaptureResolution.resolve(config, 1920, 1080, 16384));
    }

    @Test
    void rejectsSizesAboveGpuLimit() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 20000;
        config.height = 20000;

        CaptureResolution.InvalidResolutionException error = assertThrows(
                CaptureResolution.InvalidResolutionException.class,
                () -> CaptureResolution.resolve(config, 1920, 1080, 16384));
        assertTrue(error.getMessage().contains("16384"));
        assertTrue(error.getMessage().contains("20000x20000"));
    }

    @Test
    void rejectsSizesAboveHardLimit() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 70000;

        assertThrows(CaptureResolution.InvalidResolutionException.class,
                () -> CaptureResolution.resolve(config, 1920, 1080, Integer.MAX_VALUE));
    }
}
