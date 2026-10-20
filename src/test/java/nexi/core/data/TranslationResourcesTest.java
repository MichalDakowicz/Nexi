package nexi.core.data;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TranslationResourcesTest {
    @Test void polishOverridesMatchEnglishKeysAndFormattingArguments() throws Exception {
        var directory = Path.of("src/main/resources/assets/nexi/lang");
        JsonObject english = JsonParser.parseString(Files.readString(directory.resolve("en_us.json"))).getAsJsonObject();
        JsonObject polish = JsonParser.parseString(Files.readString(directory.resolve("pl_pl.json"))).getAsJsonObject();
        var placeholders = Pattern.compile("%(?:[0-9]+\\$)?[sd]");
        assertTrue(polish.size() >= 100);
        for (var entry : polish.entrySet()) {
            assertTrue(english.has(entry.getKey()), entry.getKey());
            assertEquals(placeholders.matcher(english.get(entry.getKey()).getAsString()).results().map(result -> result.group()).toList(),
                    placeholders.matcher(entry.getValue().getAsString()).results().map(result -> result.group()).toList(), entry.getKey());
        }
    }
    @Test void staticNexiUiKeysHaveEnglishFallbacks() throws Exception {
        var english = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/nexi/lang/en_us.json"))).getAsJsonObject();
        var keys = Pattern.compile("(?:translatable|translatableWithFallback)\\(\"((?:key|screen|recipe|search|transfer|cheat)\\.nexi\\.[^\"]+)\"");
        try (var paths = Files.walk(Path.of("src/main/java"))) {
            for (var path : paths.filter(file -> file.toString().endsWith(".java")).toList()) {
                var matcher = keys.matcher(Files.readString(path));
                while (matcher.find()) {
                    String key = matcher.group(1);
                    if (key.endsWith(".")) continue;
                    assertTrue(english.has(key), path + ": missing " + key);
                }
            }
        }
    }
}
