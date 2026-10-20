package nexi.core.recipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.MaterialPlan.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class InventoryMaterialPlanTest {
    private static Part<String> part(String item, long count) { return new Part<>(item, count); }
    private static Supply<String> stock(String item, int count) { return new Supply<>(item, count); }
    @SafeVarargs
    private static Formula<String> recipe(String output, long count, Part<String>... inputs) {
        return new Formula<>("recipe:" + output, output, count, List.of(inputs));
    }
    @SafeVarargs
    private static Plan<String> plan(String root, long count, Formula<String>... recipes) {
        var byOutput = new HashMap<String, Formula<String>>();
        for (var recipe : recipes) byOutput.put(recipe.output(), recipe);
        return MaterialPlan.calculate(root, count, item -> byOutput.containsKey(item)
                ? Choice.recipe(byOutput.get(item)) : Choice.raw());
    }

    @Test
    void noStockMatchesOriginalTotalsIncludingRoundingAndSurplus() {
        var full = plan("torch", 5, recipe("torch", 4, part("stick", 1), part("coal", 1)),
                recipe("stick", 4, part("plank", 2)), recipe("plank", 4, part("log", 1)));
        var result = InventoryMaterialPlan.calculate(full, List.of());
        assertTrue(result.complete());
        assertEquals(full.materials(), result.materials());
        assertEquals(full.surplus(), result.surplus());
        for (var node : full.nodes()) {
            assertEquals(node.required(), result.nodes().get(node.resource()).remaining());
            assertEquals(node.batches(), result.nodes().get(node.resource()).batches());
        }
    }

    @Test
    void ownedGoalRemovesEntireDependencyDemandWithoutChangingFullCosts() {
        var full = plan("goal", 3, recipe("goal", 2, part("raw", 5)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("goal", 7)));
        assertEquals(3, result.nodes().get("goal").used());
        assertEquals(0, result.nodes().get("goal").remaining());
        assertEquals(0, result.nodes().get("raw").required());
        assertTrue(result.materials().isEmpty());
        assertTrue(result.surplus().isEmpty());
        assertEquals(List.of(part("raw", 10)), full.materials());
    }

    @Test
    void partialOwnedOutputRoundsRemainingBatchesRatherThanScalingOriginalLeafTotals() {
        var full = plan("torch", 5, recipe("torch", 4, part("stick", 1), part("coal", 1)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("torch", 2)));
        assertEquals(3, result.nodes().get("torch").remaining());
        assertEquals(1, result.nodes().get("torch").batches());
        assertEquals(List.of(part("stick", 1), part("coal", 1)), result.materials());
        assertEquals(List.of(part("torch", 1)), result.surplus());
    }

    @Test
    void ownedIntermediatePrunesInputsButNotIndependentBranches() {
        var full = plan("goal", 1, recipe("goal", 1, part("made", 3), part("raw", 2)),
                recipe("made", 2, part("ore", 3)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("made", 2), stock("ore", 2), stock("raw", 1)));
        assertEquals(1, result.nodes().get("made").remaining());
        assertEquals(1, result.nodes().get("made").batches());
        assertEquals(List.of(part("raw", 1), part("ore", 1)), result.materials());
        assertEquals(List.of(part("made", 1)), result.surplus());
    }

    @Test
    void sharedResourceAtUnequalDepthsConsumesStockOnlyOnceAfterAllParents() {
        var full = plan("goal", 1, recipe("goal", 1, part("shared", 2), part("branch", 1)),
                recipe("branch", 1, part("shared", 3)), recipe("shared", 2, part("raw", 4)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("shared", 2), stock("raw", 3)));
        assertEquals(5, result.nodes().get("shared").required());
        assertEquals(2, result.nodes().get("shared").used());
        assertEquals(2, result.nodes().get("shared").batches());
        assertEquals(List.of(part("raw", 5)), result.materials());
        assertEquals(List.of(part("shared", 1)), result.surplus());
    }

    @Test
    void ownedParentReducesSharedDemandBeforeStockAndRounding() {
        var full = plan("goal", 1, recipe("goal", 1, part("a", 1), part("b", 1)),
                recipe("a", 1, part("shared", 2)), recipe("b", 1, part("shared", 3)),
                recipe("shared", 2, part("raw", 4)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("a", 1), stock("shared", 1)));
        assertEquals(3, result.nodes().get("shared").required());
        assertEquals(2, result.nodes().get("shared").remaining());
        assertEquals(List.of(part("raw", 4)), result.materials());
    }

    @Test
    void splitStockCombinesAboveIntRangeAndDoesNotMutateSupplies() {
        var supplies = List.of(stock("raw", Integer.MAX_VALUE), stock("raw", Integer.MAX_VALUE), stock("raw", 0));
        var full = plan("raw", 5_000_000_000L);
        var result = InventoryMaterialPlan.calculate(full, supplies);
        assertEquals(4_294_967_294L, result.nodes().get("raw").available());
        assertEquals(List.of(part("raw", 705_032_706L)), result.materials());
        assertEquals(Integer.MAX_VALUE, supplies.getFirst().count());
    }

    @Test
    void exactComponentVariantsDoNotBorrowEachOthersStock() {
        var full = plan("goal", 1, recipe("goal", 1, part("book:plain", 2), part("book:named", 1)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("book:plain", 10), stock("book:other", 10)));
        assertEquals(List.of(part("book:named", 1)), result.materials());
        assertEquals(0, result.nodes().get("goal").craftableBatches());
    }

    @Test
    void unsupportedBranchMayBeSatisfiedByExactOwnedItems() {
        var full = MaterialPlan.calculate("goal", 2, item -> item.equals("goal")
                ? Choice.recipe(recipe("goal", 1, part("custom", 1))) : Choice.blocked(Reason.UNSUPPORTED));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("custom", 2)));
        assertFalse(full.complete());
        assertTrue(result.complete());
        assertTrue(result.materials().isEmpty());
        assertEquals(2, result.nodes().get("goal").craftableBatches());
    }

    @Test
    void unresolvedMissingCountIsReducedButNeverReclassifiedAsRaw() {
        var full = MaterialPlan.calculate("custom", 5, ignored -> Choice.<String>blocked(Reason.UNSUPPORTED));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("custom", 2)));
        assertFalse(result.complete());
        assertTrue(result.materials().isEmpty());
        assertEquals(List.of(new Problem<>("custom", Reason.UNSUPPORTED, 3)), result.problems());
    }

    @Test
    void cyclicRouteNeverExpandsButOwnedGoalCanComplete() {
        var full = plan("loop", 2, recipe("loop", 1, part("loop", 1)));
        assertEquals(Reason.CYCLE, full.problems().getFirst().reason());
        assertTrue(InventoryMaterialPlan.calculate(full, List.of(stock("loop", 2))).complete());
        assertEquals(1, InventoryMaterialPlan.calculate(full, List.of(stock("loop", 1))).problems().getFirst().required());
    }

    @Test
    void readinessCountsWholeBatchesWithMergedInputsAndBottleneck() {
        var full = plan("goal", 4, recipe("goal", 1, part("raw", 1), part("raw", 2), part("other", 2)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("raw", 11), stock("other", 5)));
        assertEquals(2, result.nodes().get("goal").craftableBatches());
        assertEquals(List.of(part("raw", 1), part("other", 3)), result.materials());
    }

    @Test
    void unknownExtraInventoryDoesNotExpandRoutesOrInventNegativeNeeds() {
        var full = plan("goal", 1, recipe("goal", 1, part("raw", 2)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("raw", 50), stock("unrelated", 100)));
        assertTrue(result.materials().isEmpty());
        assertFalse(result.nodes().containsKey("unrelated"));
        assertEquals(2, result.nodes().get("raw").used());
        assertEquals(1, result.nodes().get("goal").craftableBatches());
    }

    @Test
    void numericFailureDoesNotPresentPartialProgressOrReadyRecipes() {
        var full = plan("goal", Long.MAX_VALUE, recipe("goal", 1, part("raw", 2)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("goal", 1)));
        assertFalse(result.calculable());
        assertTrue(result.nodes().isEmpty());
        assertTrue(result.materials().isEmpty());
        assertEquals(Reason.AMOUNT_LIMIT, result.problems().getFirst().reason());
        assertTrue(CraftingPlanEntries.create(full, result).isEmpty());
    }

    @Test
    void freshSnapshotsDoNotKeepPreviousWorldStock() {
        var full = plan("goal", 1, recipe("goal", 1, part("raw", 1)));
        var owned = InventoryMaterialPlan.calculate(full, List.of(stock("raw", 1)));
        var empty = InventoryMaterialPlan.calculate(full, List.of());
        assertTrue(owned.materials().isEmpty());
        assertEquals(List.of(part("raw", 1)), empty.materials());
        assertThrows(UnsupportedOperationException.class, () -> owned.nodes().clear());
        assertThrows(UnsupportedOperationException.class, () -> empty.materials().clear());
    }

    @Test
    void randomSharedGraphsConserveDemandStockAndWholeBatches() {
        var random = new Random(58102);
        for (int iteration = 0; iteration < 1_000; iteration++) {
            int target = random.nextInt(99) + 1;
            var full = plan("goal", target, recipe("goal", random.nextInt(4) + 1, part("a", 2), part("shared", 1)),
                    recipe("a", random.nextInt(4) + 1, part("shared", 3)),
                    recipe("shared", random.nextInt(4) + 1, part("ore", 2)));
            var supplies = List.of(stock("goal", random.nextInt(100)), stock("a", random.nextInt(100)),
                    stock("shared", random.nextInt(100)), stock("ore", random.nextInt(100)));
            var result = InventoryMaterialPlan.calculate(full, supplies);
            assertTrue(result.calculable());
            var demand = new HashMap<String, Long>();
            demand.put("goal", (long) target);
            for (var node : full.nodes()) {
                var current = result.nodes().get(node.resource());
                assertEquals(demand.getOrDefault(node.resource(), 0L), current.required());
                assertEquals(current.required(), current.used() + current.remaining());
                assertTrue(current.used() <= current.available());
                assertTrue(current.remaining() <= node.required());
                if (node.choice().formula().isPresent()) {
                    var formula = node.choice().formula().get();
                    assertEquals(current.batches() * formula.count(), current.produced());
                    assertEquals(current.produced() - current.remaining(), current.surplus());
                    for (var input : formula.inputs()) demand.merge(input.resource(), current.batches() * input.count(), Long::sum);
                }
            }
        }
    }

    @Test
    void syntheticFavoritesKeepRecipesBeforeLeavesWithExactOutstandingCounts() {
        var full = plan("goal", 3, recipe("goal", 1, part("made", 2), part("raw", 1)),
                recipe("made", 2, part("ore", 1)));
        var result = InventoryMaterialPlan.calculate(full, List.of(stock("made", 3), stock("raw", 2), stock("ore", 1)));
        var entries = CraftingPlanEntries.create(full, result);
        assertEquals(List.of("goal", "made", "raw", "ore"), entries.stream().map(CraftingPlanEntries.Entry::resource).toList());
        assertEquals(CraftingPlanEntries.State.SOME_INPUTS, entries.getFirst().state());
        assertEquals(3, entries.get(1).remaining());
        assertEquals(6, entries.get(1).total());
        assertEquals(2, entries.get(1).batches());
        assertEquals(1, entries.get(1).craftableBatches());
        assertEquals(1, entries.get(2).remaining());
        assertTrue(entries.get(2).recipe().isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> entries.clear());
    }

    @Test
    void syntheticReadinessDistinguishesAllSomeMissingAndUnresolved() {
        var full = plan("goal", 2, recipe("goal", 1, part("raw", 2)));
        for (int count = 0; count <= 4; count++) {
            var entries = CraftingPlanEntries.create(full, InventoryMaterialPlan.calculate(full, List.of(stock("raw", count))));
            var expected = count >= 4 ? CraftingPlanEntries.State.ALL_INPUTS
                    : count >= 2 ? CraftingPlanEntries.State.SOME_INPUTS : CraftingPlanEntries.State.MISSING;
            assertEquals(expected, entries.getFirst().state());
        }
        var unsupported = MaterialPlan.calculate("custom", 2, ignored -> Choice.<String>blocked(Reason.UNSUPPORTED));
        var entries = CraftingPlanEntries.create(unsupported, InventoryMaterialPlan.calculate(unsupported, List.of()));
        assertEquals(CraftingPlanEntries.State.UNRESOLVED, entries.getFirst().state());
    }

    @Test
    void completedGoalRemovesSyntheticRowsAndOriginalPlanStillAvailable() {
        var full = plan("goal", 2, recipe("goal", 1, part("raw", 2)));
        assertTrue(CraftingPlanEntries.create(full, InventoryMaterialPlan.calculate(full, List.of(stock("goal", 2)))).isEmpty());
        assertEquals(2, CraftingPlanEntries.create(full, InventoryMaterialPlan.calculate(full, List.of())).size());
        assertEquals(List.of(part("raw", 4)), full.materials());
    }
}
