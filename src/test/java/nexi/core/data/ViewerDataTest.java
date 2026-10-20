package nexi.core.data;

import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ViewerDataTest {
    @Test void layeredTagIconsPreserveComponentsAndDefensiveCopies() {
        var data = new ViewerData(); var warnings = new ArrayList<String>();
        data.merge(JsonParser.parseString("""
                {"version":1,"tag_icons":{"minecraft:logs":"minecraft:oak_log","c:metals":{"id":"minecraft:iron_ingot","components":{"minecraft:custom_model_data":{"strings":["tag"]}}}}}
                """).getAsJsonObject(), warnings::add);
        data.tagIcon("c:metals").getAsJsonObject().addProperty("id", "changed");
        assertEquals("minecraft:iron_ingot", data.tagIcon("c:metals").getAsJsonObject().get("id").getAsString());
        data.merge(JsonParser.parseString("{\"version\":1,\"tag_icons\":{\"minecraft:logs\":\"minecraft:birch_log\"}}")
                .getAsJsonObject(), warnings::add);
        assertEquals("minecraft:birch_log", data.tagIcon("minecraft:logs").getAsString()); assertTrue(warnings.isEmpty());
    }
    @Test void layersOverrideAliasesAndCategoryFieldsButMergeFilters() {
        var data = new ViewerData();
        var warnings = new ArrayList<String>();
        data.merge(JsonParser.parseString("""
                {"version":1,"aliases":{"minecraft:stick":["rod"]},
                "categories":{"crafting":{"order":5,"visible":false}},"hide_recipes":["one"]}
                """).getAsJsonObject(), warnings::add);
        data.merge(JsonParser.parseString("""
                {"version":1,"aliases":{"minecraft:stick":["shaft"]},
                "categories":{"crafting":{"visible":true}},"hide_recipes":["two"]}
                """).getAsJsonObject(), warnings::add);
        assertEquals(List.of("shaft"), data.aliases().get("minecraft:stick"));
        assertEquals(new ViewerData.Category(5, true), data.categories().get("crafting"));
        assertEquals(2, data.hiddenRecipes().size());
        assertTrue(warnings.isEmpty());
    }

    @Test void malformedEntryKeepsEarlierDataAndValidSiblings() {
        var data = new ViewerData();
        var warnings = new ArrayList<String>();
        data.merge(JsonParser.parseString("""
                {"version":1,"aliases":{"ok":["valid"],"bad":false},"index_add":[false,"minecraft:stone"],
                "categories":[],"defaults":{"minecraft:stone":"minecraft:stone/0"}}
                """).getAsJsonObject(), warnings::add);
        assertEquals(List.of("valid"), data.aliases().get("ok"));
        assertEquals(1, data.additions().size());
        assertEquals(3, warnings.size());
        assertEquals("minecraft:stone/0", data.defaults().get("minecraft:stone"));
    }

    @Test void rejectsFutureVersionBeforeChangingData() {
        var data = new ViewerData();
        assertThrows(IllegalArgumentException.class, () -> data.merge(JsonParser.parseString(
                "{\"version\":2,\"hide_recipes\":[\"one\"]}").getAsJsonObject(), ignored -> {}));
        assertTrue(data.hiddenRecipes().isEmpty());
    }

    @Test void returnedStackJsonCannotMutateStoredIndexRules() {
        var data = new ViewerData();
        data.merge(JsonParser.parseString("{\"version\":1,\"index_add\":[{\"id\":\"minecraft:stone\"}]}")
                .getAsJsonObject(), ignored -> {});
        data.additions().getFirst().getAsJsonObject().addProperty("id", "changed");
        assertEquals("minecraft:stone", data.additions().getFirst().getAsJsonObject().get("id").getAsString());
    }
}
