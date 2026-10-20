package nexi.core.library;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

/** Registry-independent envelope. New optional fields keep existing version-one scope files readable. */
public record SavedLibraryData(JsonArray favorites, JsonArray recent, JsonArray crafted, int sidebarSource) {
    public SavedLibraryData {
        if (favorites.size() > 2048 || recent.size() > 128 || crafted.size() > 128) {
            throw new IllegalArgumentException("Saved-item list exceeds supported capacity");
        }
        if (sidebarSource < 0 || sidebarSource > 4) throw new IllegalArgumentException("Unsupported sidebar source");
    }

    public static SavedLibraryData read(JsonObject root) {
        if (integer(root, "version") != 1) throw new IllegalArgumentException("Unsupported saved-item format");
        return new SavedLibraryData(root.getAsJsonArray("favorites"), root.getAsJsonArray("recent"),
                root.has("crafted") ? root.getAsJsonArray("crafted") : new JsonArray(),
                root.has("sidebarSource") ? integer(root, "sidebarSource") : 0);
    }

    private static int integer(JsonObject root, String key) {
        var value = root.getAsJsonPrimitive(key);
        if (value == null || !value.isNumber()) throw new IllegalArgumentException("Expected integer " + key);
        return value.getAsBigDecimal().intValueExact();
    }

    public JsonObject write() {
        JsonObject root = new JsonObject();
        root.addProperty("version", 1);
        root.add("favorites", this.favorites.deepCopy());
        root.add("recent", this.recent.deepCopy());
        root.add("crafted", this.crafted.deepCopy());
        root.addProperty("sidebarSource", this.sidebarSource);
        return root;
    }
}
