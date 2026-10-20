package nexi.core.library;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RecipeDefaultsTest {
    private static JsonElement stack(String item, String components) {
        var json = new JsonObject();
        json.addProperty("id", item);
        json.addProperty("count", 1);
        json.add("components", JsonParser.parseString(components));
        return json;
    }

    @Test void exactComponentsHaveIndependentReplaceAndUnsetBehavior() {
        var plain = stack("minecraft:potion", "{}");
        var water = stack("minecraft:potion", "{\"minecraft:potion_contents\":{\"potion\":\"minecraft:water\"}}");
        var defaults = new RecipeDefaults(8);
        defaults.set(plain, "test:plain/0");
        defaults.set(water, "test:water/0");
        defaults.set(plain, "test:other/0");
        assertEquals(2, defaults.entries().size());
        assertEquals("test:other/0", defaults.recipe(plain));
        assertEquals("test:water/0", defaults.recipe(water));
        assertTrue(defaults.remove(plain));
        assertFalse(defaults.remove(plain));
        assertEquals("test:water/0", defaults.recipe(water));
    }

    @Test void restartRoundTripRetainsUnknownOutputsAndMissingRecipeIds(@TempDir Path directory) throws Exception {
        var defaults = new RecipeDefaults(4);
        var missing = stack("missing_mod:tool", "{\"missing_mod:custom\":{\"value\":9}}");
        defaults.set(missing, "missing_mod:removed_recipe/1");
        defaults.set(stack("minecraft:iron_ingot", "{}"), "minecraft:iron_ingot_from_smelting_iron_ore/0");
        Path path = directory.resolve("shared.json");
        AtomicFile.write(path, defaults.write());
        var restored = new RecipeDefaults(4);
        restored.read(Files.readString(path));
        restored.set(stack("minecraft:stone", "{}"), "minecraft:stone/0");
        assertEquals(missing, restored.entries().getFirst().output());
        assertEquals("missing_mod:removed_recipe/1", restored.recipe(missing),
                () -> "original=" + missing + " restored=" + restored.entries());
        assertEquals(3, restored.entries().size());
        assertEquals(defaults.entries(), restored.entries().subList(0, 2));
        assertTrue(restored.set(missing, "missing_mod:replacement/0"));
        assertEquals(3, restored.entries().size());
        assertEquals("missing_mod:replacement/0", restored.recipe(missing));
        assertTrue(restored.remove(missing));
        assertEquals(2, restored.entries().size());
    }

    @Test void malformedOrFutureFilesNeverReplaceExistingMemory() {
        var defaults = new RecipeDefaults(3);
        defaults.set(stack("minecraft:stone", "{}"), "minecraft:stone/0");
        String original = defaults.write();
        for (String bad : List.of("{", "{\"version\":2,\"defaults\":[]}", "{\"version\":1.5,\"defaults\":[]}", "{\"version\":1}",
                "{\"version\":1,\"defaults\":[{\"output\":{},\"recipe\":\"ok/0\"},{\"recipe\":\"bad/0\"}]}",
                "{\"version\":1,\"defaults\":[{\"output\":{},\"recipe\":\"\"}]}")) {
            assertThrows(RuntimeException.class, () -> defaults.read(bad));
            assertEquals(original, defaults.write());
        }
    }

    @Test void duplicateOutputsAndOverCapacityFilesAreRejectedAsWhole() {
        var defaults = new RecipeDefaults(1);
        defaults.set(stack("minecraft:stone", "{}"), "minecraft:stone/0");
        String original = defaults.write();
        String duplicate = "{\"version\":1,\"defaults\":[{\"output\":{},\"recipe\":\"x/0\"},{\"output\":{},\"recipe\":\"y/0\"}]}";
        var wider = new RecipeDefaults(3);
        assertThrows(IllegalArgumentException.class, () -> wider.read(duplicate));
        assertThrows(IllegalArgumentException.class, () -> defaults.read(duplicate));
        assertEquals(original, defaults.write());
    }

    @Test void capacityAllowsReplacementAndFailedChangesAreAtomic() {
        var defaults = new RecipeDefaults(1);
        var old = stack("minecraft:stone", "{}");
        var updated = stack("minecraft:stone", "{\"test:migrated\":true}");
        assertTrue(defaults.set(old, "test:first/0"));
        assertTrue(defaults.set(old, "test:second/0"));
        String before = defaults.write();
        assertFalse(defaults.set(updated, "test:other/0"));
        assertEquals(before, defaults.write());
        assertThrows(IllegalArgumentException.class, () -> defaults.replace(List.of(old), updated, ""));
        assertEquals(before, defaults.write());
        assertTrue(defaults.replace(List.of(old), updated, "test:new/0"));
        assertNull(defaults.recipe(old));
        assertEquals("test:new/0", defaults.recipe(updated));
    }

    @Test void callerMutationCannotCorruptStoredIdentityOrSnapshots() {
        var output = stack("minecraft:stone", "{}").getAsJsonObject();
        var defaults = new RecipeDefaults(2);
        defaults.set(output, "test:stone/0");
        String saved = defaults.write();
        output.addProperty("id", "minecraft:dirt");
        var snapshot = defaults.entries();
        snapshot.getFirst().output().getAsJsonObject().addProperty("id", "minecraft:sand");
        assertEquals(saved, defaults.write());
        assertThrows(UnsupportedOperationException.class, snapshot::clear);
    }

    @Test void jsonPropertyOrderDoesNotSplitSameExactOutput() {
        var defaults = new RecipeDefaults(3);
        defaults.set(JsonParser.parseString("{\"id\":\"test:item\",\"components\":{\"b\":2,\"a\":1}}"), "test:a/0");
        defaults.set(JsonParser.parseString("{\"components\":{\"a\":1,\"b\":2},\"id\":\"test:item\"}"), "test:b/0");
        assertEquals(1, defaults.entries().size());
        assertEquals("test:b/0", defaults.entries().getFirst().recipe());
    }

    @Test void routePrecedenceKeepsExplicitRootAndSessionChoicesAboveDefaults() {
        var routes = List.of("test:first/0", "test:saved/0", "test:local/0");
        assertEquals(0, RecipeDefaults.routeIndex(routes, null, null));
        assertEquals(1, RecipeDefaults.routeIndex(routes, null, "test:saved/0"));
        assertEquals(2, RecipeDefaults.routeIndex(routes, "test:local/0", "test:saved/0"));
        assertEquals(0, RecipeDefaults.routeIndex(routes, "test:first/0", "test:saved/0"));
    }

    @Test void removedDefaultStaysUnresolvedUntilClearedOrLocallyOverridden() {
        var routes = List.of("test:first/0", "test:other/0");
        assertEquals(-1, RecipeDefaults.routeIndex(routes, null, "test:missing/0"));
        assertEquals(-1, RecipeDefaults.routeIndex(routes, "test:missing/0", "test:first/0"));
        assertEquals(1, RecipeDefaults.routeIndex(routes, "test:other/0", "test:missing/0"));
        assertEquals(0, RecipeDefaults.routeIndex(routes, null, null));
        assertEquals(-1, RecipeDefaults.routeIndex(List.of(), null, "test:missing/0"));
    }

    @Test void independentScopesDoNotChangeOneAnothersPreferences(@TempDir Path directory) throws Exception {
        var output = stack("minecraft:iron_ingot", "{}");
        var shared = new RecipeDefaults(2);
        var world = new RecipeDefaults(2);
        shared.set(output, "test:smelt/0");
        world.set(output, "test:craft/0");
        AtomicFile.write(directory.resolve("shared.json"), shared.write());
        AtomicFile.write(directory.resolve("world.json"), world.write());
        shared.remove(output);
        AtomicFile.write(directory.resolve("shared.json"), shared.write());
        world.read(Files.readString(directory.resolve("world.json")));
        assertEquals("test:craft/0", world.recipe(output), () -> "original=" + output + " restored=" + world.entries());
        assertTrue(shared.entries().isEmpty());
    }
}
