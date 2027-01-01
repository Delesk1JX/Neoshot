package dev.delesk1jx.neoshot;

/** Values substituted into screenshot filename placeholders. */
public record ScreenshotContext(String timestamp, String date, String world, String dimension,
                                String biome, String player, String counter) {
    public ScreenshotContext {
        timestamp = orEmpty(timestamp);
        date = orEmpty(date);
        world = orEmpty(world);
        dimension = orEmpty(dimension);
        biome = orEmpty(biome);
        player = orEmpty(player);
        counter = orEmpty(counter);
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value;
    }
}
