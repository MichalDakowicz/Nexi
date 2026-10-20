package nexi.core.library;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.Collection;
import java.util.ArrayList;
import java.util.List;

/** Serialized exact-output preferences. Unknown item/recipe data survives without a game registry. */
public final class RecipeDefaults {
    private final int limit;
    // Gson 2.14 numeric JsonElements can be equal across codec/parser representations yet have
    // different hashes. This bounded raw-data list uses structural equality, never JSON hash keys.
    // The client separately indexes successfully decoded exact ItemResources for frequent lookups.
    private final List<Preference> recipes = new ArrayList<>();

    public record Preference(JsonElement output, String recipe) {}

    public RecipeDefaults(int limit) {
        if (limit < 1) throw new IllegalArgumentException("Positive default limit required");
        this.limit = limit;
    }

    public boolean set(JsonElement output, String recipe) { return this.replace(List.of(), output, recipe); }

    public boolean replace(Collection<JsonElement> previous, JsonElement output, String recipe) {
        validate(output, recipe);
        var replacement = new ArrayList<>(this.recipes);
        replacement.removeIf(entry -> previous.contains(entry.output()) || entry.output().equals(output));
        replacement.add(new Preference(output.deepCopy(), recipe));
        if (replacement.size() > this.limit) return false;
        this.recipes.clear();
        this.recipes.addAll(replacement);
        return true;
    }

    public boolean remove(JsonElement output) { return this.recipes.removeIf(entry -> entry.output().equals(output)); }

    public String recipe(JsonElement output) {
        return this.recipes.stream().filter(entry -> entry.output().equals(output)).map(Preference::recipe).findFirst().orElse(null);
    }

    public List<Preference> entries() {
        return this.recipes.stream().map(entry -> new Preference(entry.output().deepCopy(), entry.recipe())).toList();
    }

    public void read(String contents) {
        JsonObject root = JsonParser.parseString(contents).getAsJsonObject();
        var version = root.get("version");
        if (version == null || !version.isJsonPrimitive() || !version.getAsJsonPrimitive().isNumber()
                || !version.getAsString().equals("1")) throw new IllegalArgumentException("Unsupported recipe-default format");
        JsonArray entries = root.getAsJsonArray("defaults");
        if (entries.size() > this.limit) throw new IllegalArgumentException("Recipe-default list exceeds supported capacity");
        var restored = new ArrayList<Preference>();
        for (JsonElement entry : entries) {
            var object = entry.getAsJsonObject();
            JsonElement output = object.get("output");
            if (!object.get("recipe").getAsJsonPrimitive().isString()) throw new IllegalArgumentException("Invalid recipe id");
            String recipe = object.get("recipe").getAsString();
            validate(output, recipe);
            if (restored.stream().anyMatch(previous -> previous.output().equals(output))) {
                throw new IllegalArgumentException("Duplicate recipe-default output");
            }
            restored.add(new Preference(output.deepCopy(), recipe));
        }
        // Parse the entire replacement first. A malformed later entry must not erase valid in-memory data.
        this.recipes.clear();
        this.recipes.addAll(restored);
    }

    public String write() {
        var root = new JsonObject();
        root.addProperty("version", 1);
        var entries = new JsonArray();
        this.recipes.forEach(preference -> {
            var entry = new JsonObject();
            entry.add("output", preference.output().deepCopy());
            entry.addProperty("recipe", preference.recipe());
            entries.add(entry);
        });
        root.add("defaults", entries);
        return new GsonBuilder().setPrettyPrinting().create().toJson(root);
    }

    private static void validate(JsonElement output, String recipe) {
        if (output == null || !output.isJsonObject() || recipe == null || recipe.isBlank()) {
            throw new IllegalArgumentException("Invalid recipe default");
        }
    }

    /** Local choices override saved defaults. A missing chosen id never silently changes the route. */
    public static int routeIndex(List<String> routes, String local, String saved) {
        String id = local != null ? local : saved;
        return id == null ? routes.isEmpty() ? -1 : 0 : routes.indexOf(id);
    }
}
