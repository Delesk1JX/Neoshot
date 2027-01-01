package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CapturePreviewTest {
    @Test
    void resolvesValidCustomSizeAndFormatsEstimates() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.width = 3840;
        config.height = 2160;

        CapturePreview.Result result = CapturePreview.resolve(config, 1920, 1080, 16384);

        assertTrue(result.valid);
        assertEquals(3840, result.width);
        assertEquals(2160, result.height);
        assertEquals("8.3", CapturePreview.megapixels(3840, 2160));
        assertEquals("31.6", CapturePreview.mebibytes(3840, 2160));
        assertEquals("126.6", CapturePreview.mebibytes(7680, 4320));
    }

    @Test
    void resolvesPresetAndInvalidSizes() {
        NeoshotConfig config = NeoshotConfig.defaults();
        config.resolutionMode = ResolutionMode.UHD_8K;
        CapturePreview.Result preset = CapturePreview.resolve(config, 1920, 1080, 16384);
        assertTrue(preset.valid);
        assertEquals(7680, preset.width);
        assertEquals(4320, preset.height);

        config.resolutionMode = ResolutionMode.CUSTOM;
        config.width = 8192;
        config.height = 8193;
        CapturePreview.Result invalid = CapturePreview.resolve(config, 1920, 1080, 16384);
        assertFalse(invalid.valid);
        assertEquals(CaptureResolution.Reason.TOO_MANY_PIXELS, invalid.reason);
        assertEquals(8192, invalid.requestedWidth);
        assertEquals(8193, invalid.requestedHeight);
    }
}
