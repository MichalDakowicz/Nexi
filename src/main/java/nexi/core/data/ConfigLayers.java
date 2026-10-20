package nexi.core.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.Map;

/** Detached precedence with raw unknown keys retained for future versions and optional integrations. */
public final class ConfigLayers {
    private ConfigLayers() {}
    public static JsonObject read(JsonObject root) {
        if (!root.has("version") || !root.get("version").isJsonPrimitive()
                || !root.get("version").getAsString().equals("1") || !root.has("values") || !root.get("values").isJsonObject()) {
            throw new IllegalArgumentException("Unsupported NEXI configuration profile");
        }
        return root.getAsJsonObject("values").deepCopy();
    }
    public static JsonObject write(JsonObject values) { JsonObject root = new JsonObject(); root.addProperty("version", 1); root.add("values", values.deepCopy()); return root; }
    public static JsonObject resolve(JsonObject defaults, JsonObject global, JsonObject instance) {
        var result = defaults.deepCopy();
        for (var layer : new JsonObject[]{global, instance}) for (Map.Entry<String, JsonElement> entry : layer.entrySet()) result.add(entry.getKey(), entry.getValue().deepCopy());
        return result;
    }
}
