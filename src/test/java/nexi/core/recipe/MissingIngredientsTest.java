package nexi.core.recipe;

import java.util.List;
import java.util.Set;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.MissingIngredients.Requirement;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MissingIngredientsTest {
    @Test
    void duplicateIngredientsSpendSharedCountsOnceAndKeepDisplayHoles() {
        var missing = MissingIngredients.find(List.of(new Supply<>("iron", 1), new Supply<>("iron", 1)),
                List.of(new Requirement<String>(0, "iron"::equals, 1), new Requirement<String>(2, "iron"::equals, 1),
                        new Requirement<String>(8, "iron"::equals, 1)));
        assertEquals(Set.of(8), missing);
        assertThrows(UnsupportedOperationException.class, () -> missing.add(4));
    }

    @Test
    void alternativesReassignSoAvailableExactInputDoesNotTurnRed() {
        var requirements = List.of(new Requirement<String>(0, wood -> wood.equals("oak") || wood.equals("birch"), 1),
                new Requirement<String>(1, "oak"::equals, 1));
        assertTrue(MissingIngredients.find(List.of(new Supply<>("oak", 1), new Supply<>("birch", 1)), requirements).isEmpty());
    }

    @Test
    void exactComponentsRemainMissingUntilCorrectVariantArrives() {
        record Variant(String item, String component) {}
        var water = new Variant("potion", "water");
        var healing = new Variant("potion", "healing");
        var requirement = List.of(new Requirement<Variant>(3, healing::equals, 1));
        assertEquals(Set.of(3), MissingIngredients.find(List.of(new Supply<>(water, 64)), requirement));
        assertTrue(MissingIngredients.find(List.of(new Supply<>(water, 64), new Supply<>(healing, 1)), requirement).isEmpty());
    }

    @Test
    void partialQuantitiesAndSharedInputFuelStockKeepCorrectDeficit() {
        var requirements = List.of(new Requirement<String>(0, "log"::equals, 2),
                new Requirement<String>(9, "log"::equals, 1));
        assertEquals(Set.of(9), MissingIngredients.find(List.of(new Supply<>("log", 2)), requirements));
        assertTrue(MissingIngredients.find(List.of(new Supply<>("log", 3)), requirements).isEmpty());
        assertEquals(Set.of(0, 9), MissingIngredients.find(List.of(), requirements));
    }

    @Test
    void unrelatedLargeNetworkRowsDoNotEnterAllocationMatrix() {
        var stock = new java.util.ArrayList<Supply<String>>();
        for (int row = 0; row < 10000; row++) {
            stock.add(new Supply<>("unrelated:" + row, 64));
        }
        stock.add(new Supply<>("iron", 1));
        var requirements = List.of(new Requirement<String>(0, "iron"::equals, 1), new Requirement<String>(4, "gold"::equals, 1));
        assertEquals(Set.of(4), MissingIngredients.find(stock, requirements));
        assertTrue(MissingIngredients.<String>find(stock, List.of()).isEmpty());
    }
}
