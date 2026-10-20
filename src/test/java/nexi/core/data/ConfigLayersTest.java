package nexi.core.data;

import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigLayersTest {
    private JsonObject json(String text) { return JsonParser.parseString(text).getAsJsonObject(); }
    @Test void instanceWinsAndGlobalSuppliesMissingSettingsWithoutMutatingLayers() {
        var defaults = json("{\"width\":176,\"theme\":\"TRANSPARENT\"}");
        var global = json("{\"width\":200,\"future:setting\":{\"x\":2}}"); var instance = json("{\"width\":240}");
        var resolved = ConfigLayers.resolve(defaults, global, instance);
        assertEquals(240, resolved.get("width").getAsInt()); assertEquals("TRANSPARENT", resolved.get("theme").getAsString());
        assertEquals(200, global.get("width").getAsInt()); assertFalse(defaults.has("future:setting"));
        assertEquals(global, ConfigLayers.read(ConfigLayers.write(global)));
    }
    @Test void futureProfilesRefuseBeforeRewriting() {
        var raw = json("{\"version\":2,\"values\":{\"future\":true}}");
        assertThrows(IllegalArgumentException.class, () -> ConfigLayers.read(raw)); assertEquals(2, raw.get("version").getAsInt());
    }
}
