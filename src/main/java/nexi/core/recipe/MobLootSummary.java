package nexi.core.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

/** Reads possible drops without rolling loot, inventing probabilities or constructing live entities. */
public final class MobLootSummary {
    public record Drop(String id, boolean tag, String details, boolean smelt) {
        public Drop(String id, boolean tag, String details) { this(id, tag, details, false); }
    }
    private MobLootSummary() {}

    public static List<Drop> read(JsonElement table, Function<String, JsonElement> tables) {
        var reader = new Reader(tables);
        reader.visit(table, List.of(), new HashSet<>(), 0, false);
        return List.copyOf(reader.drops);
    }

    private static final class Reader {
        private final Function<String, JsonElement> tables;
        private final List<Drop> drops = new ArrayList<>();
        private int budget = 8192;
        private Reader(Function<String, JsonElement> tables) { this.tables = tables; }

        private void visit(JsonElement value, List<String> inherited, Set<String> path, int depth, boolean smelt) {
            if (value == null || !value.isJsonObject() || depth > 32 || --this.budget < 0 || this.drops.size() >= 512) return;
            var object = value.getAsJsonObject();
            smelt |= containsSmelt(object.get("functions"), 0);
            var details = new ArrayList<>(inherited);
            for (String field : List.of("rolls", "bonus_rolls", "conditions", "functions", "weight", "quality")) {
                if (object.has(field)) details.add(label(field) + ": " + describe(object.get(field)));
            }
            String type = string(object, "type");
            if (type.equals("minecraft:item") || type.equals("minecraft:tag")) {
                String name = string(object, "name");
                if (!name.isBlank()) this.drops.add(new Drop(name, type.equals("minecraft:tag"), limit(String.join("\n", details)), smelt));
            } else if (type.equals("minecraft:loot_table")) {
                var reference = object.has("value") ? object.get("value") : object.get("name");
                if (reference != null && reference.isJsonPrimitive() && reference.getAsJsonPrimitive().isString()) {
                    String id = reference.getAsString();
                    if (path.add(id)) {
                        this.visit(this.tables.apply(id), details, path, depth + 1, smelt);
                        path.remove(id);
                    }
                } else this.visit(reference, details, path, depth + 1, smelt);
            }
            if (type.equals("minecraft:alternatives") || type.equals("minecraft:sequence") || type.equals("minecraft:group")) {
                details.add("Entry selection: " + type.substring("minecraft:".length()) + " (conditional possibilities)");
            }
            for (String field : List.of("pools", "entries", "children")) {
                var children = object.get(field);
                if (children != null && children.isJsonArray()) for (var child : children.getAsJsonArray()) this.visit(child, details, path, depth + 1, smelt);
            }
        }
    }

    private static String string(JsonObject object, String key) {
        var value = object.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : "";
    }
    private static String label(String field) {
        return switch (field) { case "rolls" -> "Pool rolls"; case "bonus_rolls" -> "Luck bonus rolls";
            case "conditions" -> "Conditions"; case "functions" -> "Count / item modifiers";
            case "weight" -> "Selection weight"; default -> "Luck quality"; };
    }
    private static String describe(JsonElement value) {
        return describe(value, 0);
    }
    private static String describe(JsonElement value, int depth) {
        if (value == null || value.isJsonNull()) return "none";
        if (depth > 12) return "...";
        if (value.isJsonPrimitive()) return value.getAsString().replace("minecraft:", "").replace('_', ' ');
        if (value.isJsonArray()) {
            var text = new ArrayList<String>();
            for (var entry : value.getAsJsonArray()) { if (text.size() == 32) break; text.add(describe(entry, depth + 1)); }
            return limit(String.join("; ", text));
        }
        var object = value.getAsJsonObject();
        String type = string(object, "type");
        if (type.equals("minecraft:uniform") || object.has("min") && object.has("max")) return describe(object.get("min"), depth + 1) + "–" + describe(object.get("max"), depth + 1);
        String kind = object.has("condition") ? string(object, "condition") : string(object, "function");
        String text = switch (kind) {
            case "minecraft:killed_by_player" -> "Killed by player";
            case "minecraft:random_chance" -> "Chance " + percent(object.get("chance"));
            case "minecraft:set_count" -> "Count " + describe(object.get("count"), depth + 1) + (object.has("add") && object.get("add").getAsBoolean() ? " added" : "");
            case "minecraft:furnace_smelt" -> "Smelt drop";
            case "minecraft:enchanted_count_increase" -> describe(object.get("enchantment"), depth + 1) + " bonus count " + describe(object.get("count"), depth + 1);
            case "minecraft:inverted" -> "Unless (" + describe(object.get("term"), depth + 1) + ")";
            case "minecraft:any_of" -> "Any of (" + describe(object.get("terms"), depth + 1) + ")";
            case "minecraft:all_of" -> "All of (" + describe(object.get("terms"), depth + 1) + ")";
            default -> {
                var parts = new ArrayList<String>();
                if (!kind.isEmpty()) parts.add(kind.replace("minecraft:", "").replace('_', ' '));
                for (var field : object.entrySet()) if (!field.getKey().equals("condition") && !field.getKey().equals("function") && !field.getKey().equals("conditions")) {
                    parts.add(field.getKey().replace('_', ' ') + ": " + describe(field.getValue(), depth + 1));
                }
                yield String.join(", ", parts);
            }
        };
        if (object.has("conditions")) text += " if " + describe(object.get("conditions"), depth + 1);
        return limit(text);
    }
    private static String percent(JsonElement value) {
        if (value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isNumber()) return value.getAsBigDecimal().movePointRight(2).stripTrailingZeros().toPlainString() + "%";
        return describe(value, 1);
    }
    private static boolean containsSmelt(JsonElement value, int depth) {
        if (value == null || depth > 12) return false;
        if (value.isJsonArray()) {
            for (var child : value.getAsJsonArray()) if (containsSmelt(child, depth + 1)) return true;
        } else if (value.isJsonObject()) {
            var object = value.getAsJsonObject();
            if (string(object, "function").equals("minecraft:furnace_smelt")) return true;
            for (var field : object.entrySet()) if (containsSmelt(field.getValue(), depth + 1)) return true;
        }
        return false;
    }
    private static String limit(String text) { return text.length() > 2048 ? text.substring(0, 2045) + "..." : text; }
}
