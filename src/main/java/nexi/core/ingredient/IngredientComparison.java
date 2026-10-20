package nexi.core.ingredient;

import com.google.gson.JsonElement;
import java.util.List;

/** Viewer comparison only. Server recipe predicates and physical inventory resource identity stay exact. */
public enum IngredientComparison {
    EXACT, IGNORE_NAME_AND_DAMAGE, TYPE_ONLY;
    public boolean matches(IngredientValue expected, IngredientValue candidate) {
        if (!expected.type().equals(candidate.type())) return false;
        if (this == EXACT || !expected.type().equals(IngredientValue.ITEM)) return expected.sameIdentity(candidate);
        JsonElement first = strip(expected.data()), second = strip(candidate.data());
        return first.equals(second);
    }
    private JsonElement strip(JsonElement data) {
        if (!data.isJsonObject()) return data;
        var object = data.getAsJsonObject();
        if (this == TYPE_ONLY) {
            var id = object.get("id"); var result = new com.google.gson.JsonObject();
            if (id != null) result.add("id", id); return result;
        }
        if (object.has("components") && object.get("components").isJsonObject()) {
            var components = object.getAsJsonObject("components");
            for (String key : List.of("minecraft:custom_name", "minecraft:damage")) { components.remove(key); components.remove("!" + key); }
            if (components.isEmpty()) object.remove("components");
        }
        return object;
    }
}
