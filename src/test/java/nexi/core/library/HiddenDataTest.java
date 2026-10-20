package nexi.core.library;

import com.google.gson.JsonParser;
import nexi.core.ingredient.IngredientValue;
import nexi.core.recipe.CostFraction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class HiddenDataTest {
    private IngredientValue fluid(int color) {
        return new IngredientValue(IngredientValue.FLUID, JsonParser.parseString("{\"id\":\"mod:fluid\",\"components\":{\"mod:color\":" + color + "}}"), CostFraction.of(1000, 3));
    }
    @Test void exactIdentityIgnoresAmountButPreservesComponents() {
        var data = new HiddenData(); data.hide(fluid(1), "mod:fluid", false);
        assertTrue(data.hidden(fluid(1).withAmount(CostFraction.ONE), "mod:fluid"));
        assertFalse(data.hidden(fluid(2), "mod:fluid"));
    }
    @Test void allVariantsAndUnknownEntriesSurviveRoundTrip() {
        var data = new HiddenData(); data.hide(fluid(1), "mod:fluid", true);
        var restored = HiddenData.read(data.write());
        assertTrue(restored.hidden(fluid(2), "mod:fluid"));
        assertFalse(restored.hidden(fluid(2), "other:fluid"));
        var raw = JsonParser.parseString("{\"version\":1,\"ids\":[],\"exact\":[{\"future\":2}]}").getAsJsonObject();
        assertEquals(raw, HiddenData.read(raw).write());
        restored.clear(); assertEquals(0, restored.size());
    }
    @Test void rejectsFutureVersion() { assertThrows(IllegalArgumentException.class, () -> HiddenData.read(JsonParser.parseString("{\"version\":2}").getAsJsonObject())); }
}
