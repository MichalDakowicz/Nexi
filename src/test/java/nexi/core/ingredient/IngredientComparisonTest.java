package nexi.core.ingredient;

import com.google.gson.JsonParser;
import nexi.core.recipe.CostFraction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IngredientComparisonTest {
    private IngredientValue item(String components) { return new IngredientValue(IngredientValue.ITEM,
            JsonParser.parseString("{\"id\":\"mod:tool\",\"components\":" + components + "}"), CostFraction.ONE); }
    @Test void optionalDisplayComparisonPreservesOtherComponentsAndNeverMutatesValues() {
        var first = item("{\"minecraft:damage\":4,\"minecraft:custom_name\":\"One\",\"mod:power\":2}");
        var other = item("{\"minecraft:damage\":5,\"minecraft:custom_name\":\"Two\",\"mod:power\":2}");
        assertFalse(IngredientComparison.EXACT.matches(first, other));
        assertTrue(IngredientComparison.IGNORE_NAME_AND_DAMAGE.matches(first, other));
        assertFalse(IngredientComparison.IGNORE_NAME_AND_DAMAGE.matches(first, item("{\"mod:power\":3}")));
        assertTrue(IngredientComparison.TYPE_ONLY.matches(first, item("{\"mod:power\":3}")));
        assertTrue(first.data().getAsJsonObject().getAsJsonObject("components").has("minecraft:damage"));
    }
    @Test void fluidsNeverDropComponentsUnderItemRule() {
        var a = new IngredientValue(IngredientValue.FLUID, JsonParser.parseString("{\"id\":\"mod:fluid\",\"color\":1}"), CostFraction.ONE);
        var b = new IngredientValue(IngredientValue.FLUID, JsonParser.parseString("{\"id\":\"mod:fluid\",\"color\":2}"), CostFraction.ONE);
        assertFalse(IngredientComparison.TYPE_ONLY.matches(a, b));
    }
}
