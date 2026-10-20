package nexi.core.recipe;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.MaterialPlan.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RecipeEffectsTest {
    private static Part<String> part(String resource, long amount) { return new Part<>(resource, amount); }
    private static RecipeEffects<String> effects(List<Part<String>> returned, List<Part<String>> catalysts) {
        return new RecipeEffects<>(returned, catalysts, List.of(), Map.of(), CostFraction.ONE);
    }
    private static RecipeEffects<String> tool(long damage, long durability) {
        return new RecipeEffects<>(List.of(), List.of(), List.of(new RecipeEffects.Tool<>("tool", 1, damage, durability)), Map.of(), CostFraction.ONE);
    }
    @SafeVarargs
    private static Plan<String> plan(String root, long target, Formula<String>... formulas) {
        var routes = new HashMap<String, Formula<String>>();
        for (var formula : formulas) routes.put(formula.output(), formula);
        return MaterialPlan.calculate(root, target, resource -> routes.containsKey(resource)
                ? Choice.recipe(routes.get(resource)) : Choice.raw());
    }
    private static Formula<String> formula(String root, List<Part<String>> inputs, RecipeEffects<String> effects) {
        return new Formula<>("recipe:" + root, root, 1, inputs, effects);
    }

    @Test void cakeBucketsReturnPerBatchWithoutInventingAnUpfrontSupply() {
        var cake = formula("cake", List.of(part("milk_bucket", 3), part("wheat", 3)), effects(List.of(part("bucket", 3)), List.of()));
        var full = plan("cake", 4, cake);
        assertEquals(List.of(part("milk_bucket", 12), part("wheat", 12)), full.materials());
        assertEquals(List.of(part("bucket", 12)), full.returned());
        assertFalse(full.estimated());
        var progress = InventoryMaterialPlan.calculate(full, List.of(new Supply<>("cake", 2), new Supply<>("milk_bucket", 3)));
        assertEquals(List.of(part("milk_bucket", 3), part("wheat", 6)), progress.materials());
        assertEquals(List.of(part("bucket", 6)), progress.returned());
        assertEquals(12, full.returned().getFirst().count());
    }

    @Test void returnedResourceIsNotBorrowedBeforeItsRecipeRuns() {
        var made = formula("made", List.of(part("filled", 1)), effects(List.of(part("bucket", 1)), List.of()));
        var goal = formula("goal", List.of(part("made", 1), part("bucket", 1)), RecipeEffects.none());
        var full = plan("goal", 2, goal, made);
        assertTrue(full.materials().contains(part("bucket", 2)));
        assertEquals(List.of(part("bucket", 2)), full.returned());
    }

    @Test void returnedExactComponentVariantsStaySeparateAndImmutable() {
        var full = plan("goal", 2, formula("goal", List.of(part("raw", 1)),
                effects(List.of(part("bucket:plain", 1), part("bucket:named", 1)), List.of())));
        assertEquals(List.of(part("bucket:plain", 2), part("bucket:named", 2)), full.returned());
        assertThrows(UnsupportedOperationException.class, () -> full.returned().clear());
    }

    @Test void unchangedCatalystNeedsOneReserveForManyBatches() {
        var full = plan("goal", 99, formula("goal", List.of(part("mold", 1), part("raw", 2)), effects(List.of(), List.of(part("mold", 1)))));
        assertEquals(List.of(part("mold", 1), part("raw", 198)), full.materials());
        var progress = InventoryMaterialPlan.calculate(full, List.of(new Supply<>("mold", 1), new Supply<>("raw", 198)));
        assertTrue(progress.materials().isEmpty());
        assertEquals(99, progress.nodes().get("goal").craftableBatches());
    }

    @Test void sharedCatalystsReserveMaximumConcurrentSlotsNotSumOfBranches() {
        var full = plan("goal", 10, formula("goal", List.of(part("a", 1), part("b", 1)), RecipeEffects.none()),
                formula("a", List.of(part("mold", 1)), effects(List.of(), List.of(part("mold", 1)))),
                formula("b", List.of(part("mold", 2)), effects(List.of(), List.of(part("mold", 2)))));
        assertEquals(List.of(part("mold", 2)), full.materials());
    }

    @Test void consumedAndReusableUnitsDoNotSpendTheSameReserve() {
        var full = plan("goal", 4, formula("goal", List.of(part("raw", 3)), effects(List.of(), List.of(part("raw", 1)))));
        assertEquals(List.of(part("raw", 9)), full.materials());
        var progress = InventoryMaterialPlan.calculate(full, List.of(new Supply<>("raw", 5)));
        assertEquals(2, progress.nodes().get("goal").craftableBatches());
        assertEquals(List.of(part("raw", 4)), progress.materials());
    }

    @Test void zeroConsumptionChanceIsDeterministicReusableInput() {
        var effect = new RecipeEffects<String>(List.of(), List.of(), List.of(), Map.of("mold", CostFraction.ZERO), CostFraction.ONE);
        var full = plan("goal", 100, formula("goal", List.of(part("mold", 2)), effect));
        assertEquals(List.of(part("mold", 2)), full.materials());
        assertFalse(full.estimated());
    }

    @Test void linearToolWearCountsWholeToolsAndReadinessWithoutMultiplyingByBatches() {
        var full = plan("goal", 21, formula("goal", List.of(part("tool", 1), part("raw", 1)), tool(1, 10)));
        assertEquals(List.of(part("tool", 3), part("raw", 21)), full.materials());
        var result = InventoryMaterialPlan.calculate(full, List.of(new Supply<>("tool", 1), new Supply<>("raw", 100)));
        assertEquals(10, result.nodes().get("goal").craftableBatches());
        assertEquals(List.of(part("tool", 2)), result.materials());
    }

    @Test void finalUseCanBreakAToolWithNonDivisibleDurability() {
        var full = plan("goal", 2, formula("goal", List.of(part("tool", 1)), tool(3, 5)));
        assertEquals(List.of(part("tool", 1)), full.materials());
        var result = InventoryMaterialPlan.calculate(full, List.of(new Supply<>("tool", 1)));
        assertEquals(2, result.nodes().get("goal").craftableBatches());
    }

    @Test void sharedToolWearAggregatesBeforeRoundingReplacementCounts() {
        var full = plan("goal", 3, formula("goal", List.of(part("a", 1), part("b", 1)), RecipeEffects.none()),
                formula("a", List.of(part("tool", 1)), tool(2, 10)), formula("b", List.of(part("tool", 1)), tool(2, 10)));
        assertEquals(List.of(part("tool", 2)), full.materials());
    }

    @Test void simultaneousToolSlotsStillRequireSeparateStartingTools() {
        var effect = new RecipeEffects<String>(List.of(), List.of(), List.of(new RecipeEffects.Tool<>("tool", 2, 1, 100)), Map.of(), CostFraction.ONE);
        var full = plan("goal", 1, formula("goal", List.of(part("tool", 2)), effect));
        assertEquals(List.of(part("tool", 2)), full.materials());
        assertEquals(0, InventoryMaterialPlan.calculate(full, List.of(new Supply<>("tool", 1))).nodes().get("goal").craftableBatches());
    }

    @Test void probabilisticOutputUsesRoundedExpectedBatchesAndNoGuaranteedSurplus() {
        var effect = new RecipeEffects<String>(List.of(), List.of(), List.of(), Map.of(), CostFraction.of(1, 2));
        var full = plan("goal", 5, new Formula<>("chance", "goal", 2, List.of(part("raw", 1)), effect));
        assertEquals(5, full.nodes().getFirst().batches());
        assertEquals(List.of(part("raw", 5)), full.materials());
        assertTrue(full.estimated());
        assertTrue(full.surplus().isEmpty());
        assertEquals(3, InventoryMaterialPlan.calculate(full, List.of(new Supply<>("goal", 2))).nodes().get("goal").batches());
    }

    @Test void fractionalConsumptionPreservesWholeStartingInputsAndGuaranteedOutputSurplus() {
        var effect = new RecipeEffects<String>(List.of(), List.of(), List.of(), Map.of("raw", CostFraction.of(1, 4)), CostFraction.ONE);
        var small = plan("goal", 1, new Formula<>("chance", "goal", 2, List.of(part("raw", 4)), effect));
        assertEquals(List.of(part("raw", 4)), small.materials());
        assertEquals(List.of(part("goal", 1)), small.surplus());
        var big = plan("goal", 40, formula("goal", List.of(part("raw", 4)), effect));
        assertEquals(List.of(part("raw", 40)), big.materials());
        assertEquals(1, InventoryMaterialPlan.calculate(big, List.of(new Supply<>("raw", 4))).nodes().get("goal").craftableBatches());
    }

    @Test void normalizedFractionsRemainExactAndNeverTruncatePositiveCostToZero() {
        assertEquals("1/4", CostFraction.of(2, 8).display());
        assertEquals("2", CostFraction.of(8, 4).display());
        assertEquals(1, CostFraction.of(1, Long.MAX_VALUE).ceil());
        assertEquals(CostFraction.of(1, 6), CostFraction.of(1, 2).multiply(CostFraction.of(1, 3)));
        assertEquals(CostFraction.of(3, 2), CostFraction.of(1, 2).divide(CostFraction.of(1, 3)));
        assertEquals(0, CostFraction.ZERO.ceil());
    }

    @Test void repeatedToolSlotsReserveTheirJointStartingCount() {
        var effect = new RecipeEffects<String>(List.of(), List.of(),
                List.of(new RecipeEffects.Tool<>("tool", 1, 1, 100), new RecipeEffects.Tool<>("tool", 1, 1, 100)), Map.of(), CostFraction.ONE);
        var full = plan("goal", 1, formula("goal", List.of(part("tool", 2)), effect));
        assertEquals(List.of(part("tool", 2)), full.materials());
        assertEquals(0, InventoryMaterialPlan.calculate(full, List.of(new Supply<>("tool", 1))).nodes().get("goal").craftableBatches());
    }

    @Test void chanceBudgetStillSeedsEverySlotWhenConsumedAndReusableKindsOverlap() {
        var effect = new RecipeEffects<String>(List.of(), List.of(part("raw", 2)), List.of(), Map.of("raw", CostFraction.of(1, 2)), CostFraction.ONE);
        var full = plan("goal", 1, formula("goal", List.of(part("raw", 4)), effect));
        assertEquals(List.of(part("raw", 4)), full.materials());
        assertEquals(0, InventoryMaterialPlan.calculate(full, List.of(new Supply<>("raw", 3))).nodes().get("goal").craftableBatches());
        assertTrue(CraftingPlanEntries.create(full, InventoryMaterialPlan.calculate(full, List.of())).getFirst().estimated());
    }

    @Test void toolWearOverflowNeverEscapesAsADisplayTimeCrash() {
        var full = plan("goal", Long.MAX_VALUE, formula("goal", List.of(part("tool", 1)), tool(2, 10)));
        assertFalse(full.calculable());
        assertEquals(Reason.AMOUNT_LIMIT, full.problems().getFirst().reason());
        assertTrue(full.materials().isEmpty());
    }

    @Test void invalidEffectsRejectAndNumericOverflowRefusesCompleteSummary() {
        assertThrows(IllegalArgumentException.class, () -> CostFraction.of(1, 0));
        assertThrows(IllegalArgumentException.class, () -> CostFraction.of(-1, 1));
        assertThrows(ArithmeticException.class, () -> CostFraction.ONE.divide(CostFraction.ZERO));
        assertThrows(ArithmeticException.class, () -> new CostFraction(BigInteger.ONE.shiftLeft(257), BigInteger.ONE));
        assertThrows(IllegalArgumentException.class, () -> new RecipeEffects.Tool<>("tool", 1, 2, 1));
        assertThrows(IllegalArgumentException.class, () -> new RecipeEffects<String>(List.of(), List.of(), List.of(), Map.of(), CostFraction.ZERO));
        assertThrows(IllegalArgumentException.class, () -> formula("goal", List.of(part("raw", 1)), effects(List.of(), List.of(part("raw", 2)))));
        assertThrows(IllegalArgumentException.class, () -> formula("goal", List.of(part("raw", 1)),
                new RecipeEffects<>(List.of(), List.of(), List.of(), Map.of("other", CostFraction.ONE), CostFraction.ONE)));
        var overflow = plan("goal", Long.MAX_VALUE, formula("goal", List.of(part("raw", 1)), effects(List.of(part("bucket", 2)), List.of())));
        assertFalse(overflow.calculable());
        assertTrue(overflow.returned().isEmpty());
    }

    @Test void randomReturnedAndReusableBudgetsKeepStockAndPlanIndependent() {
        var random = new Random(508231);
        for (int index = 0; index < 2_000; index++) {
            int target = random.nextInt(100) + 1, held = random.nextInt(120), stock = random.nextInt(250);
            var full = plan("goal", target, formula("goal", List.of(part("raw", 2), part("mold", 1)),
                    effects(List.of(part("returned", 3)), List.of(part("mold", 1)))));
            var progress = InventoryMaterialPlan.calculate(full, List.of(new Supply<>("goal", held), new Supply<>("raw", stock), new Supply<>("mold", 1)));
            long batches = Math.max(0, target - held);
            assertEquals(batches, progress.nodes().get("goal").batches());
            assertEquals(Math.max(0, 2 * batches - stock), progress.nodes().get("raw").remaining());
            assertEquals(batches == 0 ? List.of() : List.of(part("returned", batches * 3)), progress.returned());
            assertEquals(List.of(part("returned", target * 3L)), full.returned());
            assertEquals(batches == 0 ? 0 : 1, progress.nodes().get("mold").required());
        }
    }
}
