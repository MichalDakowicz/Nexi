package nexi.client.library;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import nexi.Nexi;
import nexi.client.ingredient.Ingredients;
import nexi.core.ingredient.IngredientValue;
import nexi.core.library.AtomicFile;
import nexi.core.library.HiddenData;

/** Shares the active bookmark scope boundary, with an independent recoverable hidden-state file. */
public final class SavedHidden {
    private record State(Path path, HiddenData data, boolean writable) {}
    private static final Map<Path, State> states = new HashMap<>();
    private SavedHidden() {}
    private static State current() {
        var scope = SavedItems.scopeIdentity();
        if (scope == null) return null;
        return states.computeIfAbsent(scope, key -> {
            Path path = key.resolveSibling(key.getFileName().toString().replace(".json", "-hidden.json"));
            try { return new State(path, Files.exists(path) ? HiddenData.read(JsonParser.parseString(Files.readString(path)).getAsJsonObject()) : new HiddenData(), true); }
            catch (Exception exception) { Nexi.LOGGER.error("NEXI hidden state unreadable; preserving {}", path, exception); return new State(path, new HiddenData(), false); }
        });
    }
    public static boolean hidden(IngredientValue value) {
        var state = current(); return state != null && state.data().hidden(value, Ingredients.describe(value).id());
    }
    public static boolean hide(IngredientValue value, boolean allVariants) {
        var state = current(); if (state == null || !state.writable()) return false;
        state.data().hide(value, Ingredients.describe(value).id(), allVariants); return save(state);
    }
    public static int count() { var state = current(); return state == null ? 0 : state.data().size(); }
    public static boolean clear() {
        var state = current(); if (state == null || !state.writable()) return false;
        state.data().clear(); return save(state);
    }
    private static boolean save(State state) {
        try {
            AtomicFile.write(state.path(), new GsonBuilder().setPrettyPrinting().create().toJson(state.data().write()));
            nexi.client.catalog.ItemCatalog.invalidate(); SavedItems.invalidate(); return true;
        } catch (Exception exception) { Nexi.LOGGER.error("NEXI could not save hidden state {}", state.path(), exception); return false; }
    }
}
