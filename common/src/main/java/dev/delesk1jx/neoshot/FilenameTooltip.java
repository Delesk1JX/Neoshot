package dev.delesk1jx.neoshot;

/** Repairs filename-tooltip placeholders after loader format sanitizing. */
public final class FilenameTooltip {
    private FilenameTooltip() {
    }

    /**
     * Forge and NeoForge rewrite unsupported {@code %d} and {@code %f} format specifiers in
     * language files to {@code %s}. Restore the two filename placeholders this affects before
     * the tooltip is displayed.
     */
    public static String restorePlaceholders(String localized) {
        if (localized == null) {
            return "";
        }
        return localized.replace("%sate%", "%date%")
                .replace("%simension%", "%dimension%")
                .replace("%sormat%", "%format%");
    }
}
