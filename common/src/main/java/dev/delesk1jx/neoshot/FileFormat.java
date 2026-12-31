package dev.delesk1jx.neoshot;

import java.util.Locale;

/** Output formats supported by the screenshot writer. */
public enum FileFormat {
    PNG,
    JPG,
    TGA,
    BMP;

    public String extension() {
        return "." + name().toLowerCase(Locale.ROOT);
    }
}
