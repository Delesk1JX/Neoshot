package dev.delesk1jx.neoshot;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LocalizationTest {
    private static final Pattern FORMAT_PLACEHOLDER = Pattern.compile("%s");

    @Test
    void allLocalesHaveTheSameKeysAndPlaceholders() throws Exception {
        Path directory = localeDirectory();
        List<Path> files;
        try (var stream = Files.list(directory)) {
            files = stream.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList();
        }
        assertEquals(19, files.size(), "expected 19 locale files");

        JsonObject english = read( directory.resolve("en_us.json"));
        Set<String> expectedKeys = new TreeSet<>(english.keySet());
        for (Path file : files) {
            JsonObject locale = read(file);
            assertEquals(expectedKeys, new TreeSet<>(locale.keySet()), file.getFileName().toString());
            for (String key : expectedKeys) {
                JsonElement value = locale.get(key);
                assertNotNull(value, file.getFileName() + " missing " + key);
                assertTrue(value.isJsonPrimitive() && value.getAsJsonPrimitive().isString(),
                        file.getFileName() + " value for " + key + " is not a string");
                String text = value.getAsString();
                assertFalse(text.isBlank(), file.getFileName() + " has blank value for " + key);
                assertEquals(countPlaceholders(english.get(key).getAsString()), countPlaceholders(text),
                        file.getFileName() + " has wrong placeholder count for " + key);
            }
        }
    }

    @Test
    void filenameTooltipContainsLiteralPlaceholders() throws Exception {
        Path directory = localeDirectory();
        List<Path> files;
        try (var stream = Files.list(directory)) {
            files = stream.filter(path -> path.getFileName().toString().endsWith(".json")).sorted().toList();
        }
        for (Path file : files) {
            String text = read(file).get("neoshot.config.filename.tooltip").getAsString();
            assertFalse(text.contains("%%"),
                    file.getFileName() + " has percent escapes in filename tooltip: " + text);
            for (String placeholder : List.of("%time%", "%date%", "%world%", "%dimension%",
                    "%biome%", "%player%", "%counter%", "%width%", "%height%", "%format%")) {
                assertTrue(text.contains(placeholder),
                        file.getFileName() + " missing " + placeholder + " in filename tooltip");
            }
            String rewritten = Pattern.compile("%(\\d+\\$)?[\\d.]*[df]").matcher(text)
                    .replaceAll(match -> match.group(1) == null ? "%s" : "%" + match.group(1) + "s");
            assertEquals(text, FilenameTooltip.restorePlaceholders(rewritten),
                    file.getFileName() + " tooltip restoration mismatch");
        }
        assertEquals("", FilenameTooltip.restorePlaceholders(null));
    }

    private static Path localeDirectory() throws Exception {
        var url = LocalizationTest.class.getClassLoader().getResource("assets/neoshot/lang/en_us.json");
        assertNotNull(url, "en_us.json not found on the test classpath");
        return Path.of(url.toURI()).getParent();
    }

    private static JsonObject read(Path file) throws Exception {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    private static int countPlaceholders(String text) {
        Matcher matcher = FORMAT_PLACEHOLDER.matcher(text);
        int count = 0;
        while (matcher.find()) {
            count++;
        }
        return count;
    }
}
