package nexi.core.library;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import nexi.core.ingredient.IngredientValue;
import nexi.core.recipe.CostFraction;

/** Raw entries survive missing adapters/mods. Counts never split a hidden identity. */
public final class HiddenData {
    private final List<JsonElement> exact = new ArrayList<>();
    private final List<String> ids = new ArrayList<>();
    public static HiddenData read(JsonObject root) {
        if (!root.has("version") || root.get("version").getAsInt() != 1) throw new IllegalArgumentException("Unsupported hidden-state version");
        HiddenData result = new HiddenData();
        root.getAsJsonArray("exact").forEach(entry -> result.exact.add(entry.deepCopy()));
        root.getAsJsonArray("ids").forEach(entry -> result.ids.add(entry.getAsString()));
        return result;
    }
    public JsonObject write() {
        JsonObject root = new JsonObject(); root.addProperty("version", 1);
        JsonArray exact = new JsonArray(); this.exact.forEach(value -> exact.add(value.deepCopy()));
        JsonArray ids = new JsonArray(); this.ids.forEach(ids::add);
        root.add("exact", exact); root.add("ids", ids); return root;
    }
    private static JsonElement identity(IngredientValue value) { return value.withAmount(CostFraction.ONE).write(); }
    public boolean hidden(IngredientValue value, String registryId) {
        return this.ids.contains(value.type() + "/" + registryId) || this.exact.contains(identity(value));
    }
    public void hide(IngredientValue value, String registryId, boolean allVariants) {
        if (allVariants) { String key = value.type() + "/" + registryId; if (!this.ids.contains(key)) this.ids.add(key); }
        else { var key = identity(value); if (!this.exact.contains(key)) this.exact.add(key); }
    }
    public int size() { return this.exact.size() + this.ids.size(); }
    public void clear() { this.exact.clear(); this.ids.clear(); }
}
