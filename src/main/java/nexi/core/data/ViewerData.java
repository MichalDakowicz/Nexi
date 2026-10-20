package nexi.core.data;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** Detached, layered pack data. A malformed entry cannot discard valid siblings or an earlier pack. */
public final class ViewerData {
    public record Category(int order, boolean visible) {}
    public record Information(String id, JsonElement stack, String text, boolean translated) {}
    public record IndexEdit(boolean remove, JsonElement stack) {}
    private final Map<String, List<String>> aliases = new LinkedHashMap<>();
    private final Map<String, Category> categories = new LinkedHashMap<>();
    private final Set<String> hiddenRecipes = new LinkedHashSet<>();
    private final List<JsonElement> additions = new ArrayList<>();
    private final List<JsonElement> removals = new ArrayList<>();
    private final List<IndexEdit> indexEdits = new ArrayList<>();
    private final List<String> order = new ArrayList<>();
    private final List<String> recipeOrder = new ArrayList<>();
    private final Map<String, String> defaults = new LinkedHashMap<>();
    private final Map<String, Information> information = new LinkedHashMap<>();
    private final Set<String> tagExclusions = new LinkedHashSet<>();
    private final Map<String, JsonElement> tagIcons = new LinkedHashMap<>();
    public JsonElement tagIcon(String id) { var icon = this.tagIcons.get(id); return icon == null ? null : icon.deepCopy(); }

    public Map<String, List<String>> aliases() { return Map.copyOf(this.aliases); }
    public Map<String, Category> categories() { return Map.copyOf(this.categories); }
    public Set<String> hiddenRecipes() { return Set.copyOf(this.hiddenRecipes); }
    public List<JsonElement> additions() { return this.additions.stream().map(JsonElement::deepCopy).toList(); }
    public List<JsonElement> removals() { return this.removals.stream().map(JsonElement::deepCopy).toList(); }
    public List<String> order() { return List.copyOf(this.order); }
    public int recipeOrder(String id) {
        int index = this.recipeOrder.indexOf(id);
        if (index < 0 && id.contains("/")) index = this.recipeOrder.indexOf(id.substring(0, id.lastIndexOf('/')));
        return index < 0 ? Integer.MAX_VALUE : index;
    }
    public List<IndexEdit> indexEdits() { return this.indexEdits.stream()
            .map(edit -> new IndexEdit(edit.remove(), edit.stack().deepCopy())).toList(); }
    public List<String> aliases(String id) { return this.aliases.getOrDefault(id, List.of()); }
    public Category category(String id) { return this.categories.get(id); }
    public boolean hiddenRecipe(String id) { return this.hiddenRecipes.contains(id); }
    public String defaultRecipe(String id) { return this.defaults.get(id); }
    public boolean tagExcluded(String id) { return this.tagExclusions.contains(id); }
    public Map<String, String> defaults() { return Map.copyOf(this.defaults); }
    public List<Information> information() { return this.information.values().stream()
            .map(entry -> new Information(entry.id(), entry.stack().deepCopy(), entry.text(), entry.translated())).toList(); }

    public void merge(JsonObject root, Consumer<String> warning) {
        if (!root.has("version") || !root.get("version").isJsonPrimitive()
                || !root.get("version").getAsString().equals("1")) {
            throw new IllegalArgumentException("Expected NEXI data version 1");
        }
        object(root, "aliases", warning, (id, value) -> {
            List<String> aliases = strings(value);
            this.aliases.put(id, aliases);
        });
        object(root, "categories", warning, (id, value) -> {
            JsonObject category = value.getAsJsonObject();
            Category previous = this.categories.getOrDefault(id, new Category(0, true));
            this.categories.put(id, new Category(category.has("order") ? category.get("order").getAsInt() : previous.order(),
                    category.has("visible") ? category.get("visible").getAsBoolean() : previous.visible()));
        });
        array(root, "hide_recipes", warning, value -> this.hiddenRecipes.add(value.getAsString()));
        array(root, "show_recipes", warning, value -> this.hiddenRecipes.remove(value.getAsString()));
        array(root, "tag_exclusions", warning, value -> this.tagExclusions.add(value.getAsString()));
        object(root, "tag_icons", warning, (id, value) -> this.tagIcons.put(id, stack(value)));
        array(root, "index_remove", warning, value -> {
            JsonElement stack = stack(value);
            this.removals.add(stack);
            this.indexEdits.add(new IndexEdit(true, stack));
        });
        array(root, "index_add", warning, value -> {
            JsonElement stack = stack(value);
            this.additions.add(stack);
            this.indexEdits.add(new IndexEdit(false, stack));
        });
        array(root, "index_order", warning, value -> {
            String id = value.getAsString();
            this.order.remove(id);
            this.order.add(id);
        });
        array(root, "recipe_order", warning, value -> {
            String id = value.getAsString();
            this.recipeOrder.remove(id);
            this.recipeOrder.add(id);
        });
        object(root, "defaults", warning, (id, value) -> this.defaults.put(id, value.getAsString()));
        object(root, "information", warning, (id, value) -> {
            JsonObject info = value.getAsJsonObject();
            this.information.put(id, new Information(id, stack(info.get("stack")), info.get("text").getAsString(),
                    info.has("translate") && info.get("translate").getAsBoolean()));
        });
    }

    private static JsonElement stack(JsonElement value) {
        if (value == null || !(value.isJsonObject() || value.isJsonPrimitive() && value.getAsJsonPrimitive().isString())) {
            throw new IllegalArgumentException("Expected item id or native ItemStack object");
        }
        return value.deepCopy();
    }

    private static List<String> strings(JsonElement value) {
        if (!value.isJsonArray()) throw new IllegalArgumentException("Expected an array of alias translation keys/text");
        List<String> result = new ArrayList<>();
        for (JsonElement entry : value.getAsJsonArray()) result.add(entry.getAsString());
        return List.copyOf(result);
    }

    private static void object(JsonObject root, String field, Consumer<String> warning,
            java.util.function.BiConsumer<String, JsonElement> consumer) {
        if (!root.has(field)) return;
        if (!root.get(field).isJsonObject()) { warning.accept(field + ": expected object"); return; }
        root.getAsJsonObject(field).entrySet().forEach(entry -> {
            try { consumer.accept(entry.getKey(), entry.getValue()); }
            catch (RuntimeException exception) { warning.accept(field + "." + entry.getKey() + ": " + exception.getMessage()); }
        });
    }

    private static void array(JsonObject root, String field, Consumer<String> warning, Consumer<JsonElement> consumer) {
        if (!root.has(field)) return;
        if (!root.get(field).isJsonArray()) { warning.accept(field + ": expected array"); return; }
        int index = 0;
        for (JsonElement value : root.getAsJsonArray(field)) {
            try { consumer.accept(value); }
            catch (RuntimeException exception) { warning.accept(field + "[" + index + "]: " + exception.getMessage()); }
            index++;
        }
    }
}
