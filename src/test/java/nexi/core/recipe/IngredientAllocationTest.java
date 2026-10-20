package nexi.core.recipe;

import java.util.List;
import nexi.core.recipe.IngredientAllocation.Demand;
import nexi.core.recipe.IngredientAllocation.Supply;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class IngredientAllocationTest {
    @Test
    void reassignsBroadAlternativeToLeaveScarceInputForExactRequirement() {
        var result = IngredientAllocation.allocate(List.of(new Supply<>("oak", 1), new Supply<>("birch", 1)),
                List.of(new Demand<String>(wood -> true, 1), new Demand<String>("oak"::equals, 1)));
        assertTrue(result.complete());
        assertEquals(List.of(0, 1), result.taken().get(0));
        assertEquals(List.of(1, 0), result.taken().get(1));
    }

    @Test
    void accountsForCountsAndOverlappingMultiItemRequirements() {
        var result = IngredientAllocation.allocate(List.of(new Supply<>("oak", 7), new Supply<>("birch", 3)),
                List.of(new Demand<String>(wood -> true, 5), new Demand<String>("oak"::equals, 5)));
        assertTrue(result.complete());
        assertEquals(List.of(2, 3), result.taken().get(0));
        assertEquals(List.of(5, 0), result.taken().get(1));
    }

    @Test
    void preservesComponentPredicatesAndDoesNotCountOtherVariant() {
        record Variant(String item, String component) {}
        var water = new Variant("potion", "water");
        var healing = new Variant("potion", "healing");
        var result = IngredientAllocation.allocate(List.of(new Supply<>(water, 12), new Supply<>(healing, 1)),
                List.of(new Demand<Variant>(healing::equals, 2)));
        assertFalse(result.complete());
        assertEquals(List.of(1), result.missing());
        assertEquals(List.of(0, 1), result.taken().getFirst());
    }

    @Test
    void missingInputsNeverCountSameSupplyTwice() {
        var result = IngredientAllocation.allocate(List.of(new Supply<>("iron", 2)),
                List.of(new Demand<String>("iron"::equals, 2), new Demand<String>("iron"::equals, 1)));
        assertEquals(1, result.missing().stream().mapToInt(Integer::intValue).sum());
        assertEquals(2, result.taken().stream().mapToInt(row -> row.getFirst()).sum());
    }

    @Test
    void largeCountsDoNotExpandIntoIndividualNodes() {
        var result = IngredientAllocation.allocate(List.of(new Supply<>("iron", Integer.MAX_VALUE)),
                List.of(new Demand<String>("iron"::equals, Integer.MAX_VALUE)));
        assertTrue(result.complete());
        assertEquals(Integer.MAX_VALUE, result.taken().getFirst().getFirst());
    }

    @Test
    void emptySuppliesAreNotPassedToIngredientPredicatesAndResultsAreImmutable() {
        var result = IngredientAllocation.allocate(List.of(new Supply<>("empty", 0)),
                List.of(new Demand<String>(item -> { fail("Empty supply tested"); return false; }, 1)));
        assertEquals(List.of(1), result.missing());
        assertThrows(UnsupportedOperationException.class, () -> result.taken().getFirst().set(0, 5));
        assertTrue(IngredientAllocation.<String>allocate(List.of(), List.of()).complete());
    }
}
