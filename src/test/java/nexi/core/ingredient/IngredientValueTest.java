package nexi.core.ingredient;

import com.google.gson.JsonParser;
import nexi.core.recipe.CostFraction;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IngredientValueTest {
    @Test void legacyItemsAndUnknownCustomTypesRoundTripWithoutRegistry() {
        var old = IngredientValue.read(JsonParser.parseString("{\"id\":\"example:missing_item\",\"components\":{\"example:rune\":7}}"));
        assertEquals(IngredientValue.ITEM, old.type());
        assertEquals(old, IngredientValue.read(old.write()));
        var custom = new IngredientValue("example:gas", JsonParser.parseString("{\"missing\":true}"), CostFraction.of(1000, 3));
        assertEquals(custom, IngredientValue.read(custom.write()));
    }

    @Test void exactFractionsSurviveAndDoNotAffectIdentity() {
        var fluid = new IngredientValue(IngredientValue.FLUID, JsonParser.parseString("{\"id\":\"minecraft:water\",\"amount\":1}"), CostFraction.of(1000, 3));
        assertTrue(fluid.sameIdentity(fluid.withAmount(CostFraction.of(1000, 1))));
        assertEquals("1000/3 mB", FluidUnits.MILLIBUCKETS.format(fluid.amount()));
        assertEquals("1/3 B", FluidUnits.BUCKETS.format(fluid.amount()));
        assertEquals("27000 droplets", FluidUnits.DROPLETS.format(fluid.amount()));
    }

    @Test void malformedFutureAndOversizedQuantitiesAreRejectedWithoutChangingInput() {
        var future = JsonParser.parseString("{\"_nexi\":2,\"unknown\":\"retain me\"}");
        String unchanged = future.toString();
        assertThrows(IllegalArgumentException.class, () -> IngredientValue.read(future));
        assertEquals(unchanged, future.toString());
        assertThrows(IllegalArgumentException.class, () -> new IngredientValue("example:bad", future, CostFraction.ZERO));
    }

    @Test void encodedAndReturnedDataCannotMutateIdentity() {
        var value = new IngredientValue("example:test", JsonParser.parseString("{\"a\":1}"), CostFraction.ONE);
        value.data().getAsJsonObject().addProperty("a", 2);
        value.write().getAsJsonObject("data").addProperty("a", 3);
        assertEquals(1, value.data().getAsJsonObject().get("a").getAsInt());
    }
}
