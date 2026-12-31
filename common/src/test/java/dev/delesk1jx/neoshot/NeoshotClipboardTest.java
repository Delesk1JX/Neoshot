package dev.delesk1jx.neoshot;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NeoshotClipboardTest {
    @Test
    void convertsLegacyAbgrPixelsToArgbInPlace() {
        // Legacy NativeImage RGBA memory order: little-endian int is AABBGGRR.
        int[] pixels = {0xFF0000FF, 0x80112233, 0x00000000};
        NeoshotClipboard.abgrToArgbInPlace(pixels);
        assertEquals(0xFFFF0000, pixels[0]);
        assertEquals(0x80332211, pixels[1]);
        assertEquals(0x00000000, pixels[2]);
    }

    @Test
    void wrapsArgbPixelsInAnImageWithoutChangingColours() {
        int[] pixels = {0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0x80FFFFFF};
        BufferedImage image = NeoshotClipboard.createImage(pixels, 2, 2);
        assertEquals(0xFFFF0000, image.getRGB(0, 0));
        assertEquals(0xFF00FF00, image.getRGB(1, 0));
        assertEquals(0xFF0000FF, image.getRGB(0, 1));
        assertEquals(0x80FFFFFF, image.getRGB(1, 1));
    }
}
