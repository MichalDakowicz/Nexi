package nexi.core.data;

import com.google.gson.JsonParser;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ViewerDataOrderingTest {
    @Test void higherPackRemovalFollowsLowerPackAddition() {
        var data = new ViewerData();
        data.merge(JsonParser.parseString("{\"version\":1,\"index_add\":[\"minecraft:stick\"]}").getAsJsonObject(), ignored -> {});
        data.merge(JsonParser.parseString("{\"version\":1,\"index_remove\":[\"minecraft:stick\"]}").getAsJsonObject(), ignored -> {});
        assertEquals(List.of(false, true), data.indexEdits().stream().map(ViewerData.IndexEdit::remove).toList());
    }

    @Test void recipePrioritiesAcceptWholeRecipeAndExactDisplayIds() {
        var data = new ViewerData();
        data.merge(JsonParser.parseString("""
                {"version":1,"recipe_order":["minecraft:sticks","minecraft:planks/1"],
                "tag_exclusions":["c:hidden"],"hide_recipes":["one","two"],"show_recipes":["one"]}
                """).getAsJsonObject(), ignored -> {});
        assertEquals(0, data.recipeOrder("minecraft:sticks/0"));
        assertEquals(1, data.recipeOrder("minecraft:planks/1"));
        assertEquals(Integer.MAX_VALUE, data.recipeOrder("minecraft:planks/0"));
        assertFalse(data.hiddenRecipe("one"));
        assertTrue(data.hiddenRecipe("two"));
        assertTrue(data.tagExcluded("c:hidden"));
    }
}
