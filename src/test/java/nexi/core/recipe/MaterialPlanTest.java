package nexi.core.recipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import nexi.core.recipe.MaterialPlan.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MaterialPlanTest {
    private static Part<String> part(String item, long count) { return new Part<>(item, count); }
    @SafeVarargs
    private static Formula<String> recipe(String output, long count, Part<String>... inputs) {
        return new Formula<>("recipe:" + output, output, count, List.of(inputs));
    }
    @SafeVarargs
    private static Plan<String> plan(String root, long count, Formula<String>... recipes) {
        Map<String, Formula<String>> byOutput = new HashMap<>();
        for (var recipe : recipes) byOutput.put(recipe.output(), recipe);
        return MaterialPlan.calculate(root, count, item -> byOutput.containsKey(item)
                ? Choice.recipe(byOutput.get(item)) : Choice.raw());
    }

    @Test
    void recursiveRoundingTracksSurplusAndExactRawTotals() {
        var result = plan("torch", 5, recipe("torch", 4, part("stick", 1), part("coal", 1)),
                recipe("stick", 4, part("plank", 2)), recipe("plank", 4, part("log", 1)));
        assertTrue(result.complete());
        assertEquals(List.of(part("coal", 2), part("log", 1)), result.materials());
        assertEquals(List.of(part("torch", 3), part("stick", 2), part("plank", 2)), result.surplus());
    }

    @Test
    void sharedIntermediateAtDifferentDepthsRoundsOnceAfterAllParents() {
        var result = plan("goal", 1, recipe("goal", 1, part("shared", 1), part("branch", 1)),
                recipe("branch", 1, part("shared", 1)), recipe("shared", 2, part("raw", 3)));
        assertEquals(List.of(part("raw", 3)), result.materials());
        assertTrue(result.surplus().isEmpty());
        var shared = result.nodes().stream().filter(node -> node.resource().equals("shared")).findFirst().orElseThrow();
        assertEquals(2, shared.required());
        assertEquals(1, shared.batches());
        assertEquals(2, shared.depth());
    }

    @Test
    void repeatedInputsMergeAndDistinctComponentVariantsStaySeparate() {
        var result = plan("goal", 2, recipe("goal", 1, part("book:plain", 1), part("book:plain", 2), part("book:named", 1)));
        assertEquals(List.of(part("book:plain", 6), part("book:named", 2)), result.materials());
    }

    @Test
    void diamondDependenciesShareSurplusInsteadOfDuplicatingBatches() {
        var result = plan("goal", 1, recipe("goal", 1, part("a", 2), part("b", 3)),
                recipe("a", 1, part("shared", 1)), recipe("b", 1, part("shared", 2)),
                recipe("shared", 3, part("ore", 1)));
        assertEquals(List.of(part("ore", 3)), result.materials());
        assertEquals(List.of(part("shared", 1)), result.surplus());
    }

    @Test
    void mutualAndSelfCyclesStopWithoutInventingRawCosts() {
        var mutual = plan("a", 1, recipe("a", 1, part("b", 1)), recipe("b", 1, part("a", 1)));
        assertFalse(mutual.complete());
        assertTrue(mutual.materials().isEmpty());
        assertEquals(Reason.CYCLE, mutual.problems().getFirst().reason());
        var self = plan("a", 1, recipe("a", 1, part("a", 1)));
        assertEquals(Reason.CYCLE, self.nodes().getFirst().choice().reason());
    }

    @Test
    void cycleInOneBranchDoesNotHideIndependentRawRequirements() {
        var result = plan("goal", 1, recipe("goal", 1, part("bad", 1), part("raw", 3)),
                recipe("bad", 1, part("bad", 1), part("unreachable", 1)));
        assertEquals(List.of(part("raw", 3)), result.materials());
        assertEquals(List.of(new Problem<>("bad", Reason.CYCLE, 1)), result.problems());
        assertFalse(result.nodes().stream().anyMatch(node -> node.resource().equals("unreachable")));
    }

    @Test
    void absentRecipesAreExplicitRawLeavesAndUserRawChoiceCanStopExpansion() {
        var result = MaterialPlan.calculate("raw", 123, ignored -> Choice.<String>raw());
        assertTrue(result.complete());
        assertEquals(List.of(part("raw", 123)), result.materials());
        assertEquals(Reason.RAW, result.nodes().getFirst().choice().reason());
    }

    @Test
    void unsupportedOrBrokenResolversProduceVisibleProblems() {
        var unsupported = MaterialPlan.calculate("dynamic", 2, ignored -> Choice.<String>blocked(Reason.UNSUPPORTED));
        assertEquals(List.of(new Problem<>("dynamic", Reason.UNSUPPORTED, 2)), unsupported.problems());
        var broken = MaterialPlan.calculate("bad", 1, ignored -> { throw new IllegalStateException("broken extension"); });
        assertFalse(broken.complete());
        assertEquals(Reason.UNSUPPORTED, broken.problems().getFirst().reason());
        var wrong = MaterialPlan.calculate("target", 1, ignored -> Choice.recipe(recipe("different", 1)));
        assertEquals(Reason.UNSUPPORTED, wrong.problems().getFirst().reason());
    }

    @Test
    void nodeAndDepthLimitsDoNotSilentlyDropIngredients() {
        var nodes = MaterialPlan.calculate("a", 1, item -> Choice.recipe(recipe(item, 1, part(item + "x", 1))), 32, 3);
        assertFalse(nodes.complete());
        assertTrue(nodes.materials().isEmpty());
        assertTrue(nodes.nodes().size() <= 3);
        var depth = MaterialPlan.calculate("a", 1, item -> Choice.recipe(recipe(item, 1, part(item + "x", 1))), 2, 10);
        assertEquals(Reason.LIMIT, depth.problems().getFirst().reason());
        assertEquals(3, depth.nodes().size());
    }

    @Test
    void amountOverflowRefusesAllNumericCostsAndLargeExactAmountStillWorks() {
        var overflow = plan("a", Long.MAX_VALUE, recipe("a", 1, part("raw", 2)));
        assertFalse(overflow.calculable());
        assertTrue(overflow.nodes().isEmpty());
        assertTrue(overflow.materials().isEmpty());
        assertEquals(Reason.AMOUNT_LIMIT, overflow.problems().getFirst().reason());
        var exact = plan("a", Long.MAX_VALUE, recipe("a", Long.MAX_VALUE, part("raw", 1)));
        assertEquals(List.of(part("raw", 1)), exact.materials());
    }

    @Test
    void oneResolutionPerExactResourceAndImmutableSnapshots() {
        var calls = new HashMap<String, Integer>();
        var result = MaterialPlan.calculate("goal", 1, item -> {
            calls.merge(item, 1, Integer::sum);
            return item.equals("goal") ? Choice.recipe(recipe("goal", 1, part("raw", 1), part("raw", 2))) : Choice.raw();
        });
        assertEquals(Map.of("goal", 1, "raw", 1), calls);
        assertThrows(UnsupportedOperationException.class, () -> result.nodes().clear());
        assertThrows(UnsupportedOperationException.class, () -> result.materials().clear());
    }

    @Test
    void invalidAmountsLimitsAndFormulasReject() {
        assertThrows(IllegalArgumentException.class, () -> MaterialPlan.calculate("a", 0, item -> Choice.raw()));
        assertThrows(IllegalArgumentException.class, () -> MaterialPlan.calculate("a", 1, item -> Choice.raw(), 0, 1));
        assertThrows(IllegalArgumentException.class, () -> part("raw", -1));
        assertThrows(IllegalArgumentException.class, () -> recipe("a", 0));
        assertThrows(IllegalArgumentException.class, () -> Choice.blocked(Reason.RECIPE));
    }
}
