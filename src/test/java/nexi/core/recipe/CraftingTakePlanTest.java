package nexi.core.recipe;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.IntStream;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Stack;
import nexi.core.recipe.CraftingTakePlan.Destination;
import nexi.core.recipe.CraftingTakePlan.Status;
import org.junit.jupiter.api.Test;

class CraftingTakePlanTest {
    private static Stack<String> s(String resource, int count) { return new Stack<>(resource, count); }
    private static Stack<String> empty() { return s("", 0); }
    private static List<Access<String>> access(int size) {
        return IntStream.range(0, size).mapToObj(ignored -> new Access<String>(true, resource -> 64)).toList();
    }
    private static List<Integer> order(int size) { return IntStream.range(0, size).boxed().toList(); }
    private static CraftingTakePlan.Plan<String> plan(List<Stack<String>> inventory, List<Stack<String>> grid,
            List<Stack<String>> returns, Stack<String> cursor, Stack<String> output, Destination destination) {
        return CraftingTakePlan.plan("", resource -> 64, inventory, access(inventory.size()), order(inventory.size()),
                order(inventory.size()), grid, returns, cursor, output, destination);
    }

    @Test void wholeOutputMustFitBeforeConsumedInputCreatesSpace() {
        var inventory = List.of(s("stone", 64));
        var result = plan(inventory, List.of(s("log", 1)), List.of(empty()), empty(), s("plank", 4), Destination.INVENTORY);
        assertEquals(Status.OUTPUT_FULL, result.status());
        assertEquals(inventory, result.inventory());
        assertEquals(List.of(s("log", 1)), result.grid());
    }

    @Test void partialOutputRoomNeverApprovesNativeDrop() {
        var result = plan(List.of(s("plank", 62)), List.of(s("log", 1)), List.of(empty()), empty(), s("plank", 4), Destination.INVENTORY);
        assertEquals(Status.OUTPUT_FULL, result.status());
        assertEquals(List.of(s("plank", 62)), result.inventory());
    }

    @Test void nativeMoveMergesThenUsesFirstEmptyInMenuOrder() {
        var inventory = List.of(empty(), s("plank", 63), empty());
        var result = CraftingTakePlan.plan("", resource -> 64, inventory, access(3), List.of(2, 1, 0), order(3),
                List.of(s("log", 2)), List.of(empty()), empty(), s("plank", 4), Destination.INVENTORY);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(empty(), s("plank", 64), s("plank", 3)), result.inventory());
        assertEquals(List.of(s("log", 1)), result.grid());
    }

    @Test void nativeMoveCannotCombineSeveralSmallEmptySlots() {
        var result = CraftingTakePlan.plan("", resource -> 64, List.of(empty(), empty()),
                List.of(new Access<String>(true, resource -> 2), new Access<String>(true, resource -> 2)), order(2), order(2),
                List.of(s("log", 1)), List.of(empty()), empty(), s("plank", 4), Destination.INVENTORY);
        assertEquals(Status.OUTPUT_FULL, result.status());
    }

    @Test void consumedBucketReturnsToItsGridCellEvenWithFullInventory() {
        var result = plan(List.of(s("stone", 64)), List.of(s("milk_bucket", 1)), List.of(s("bucket", 1)),
                empty(), s("cake", 1), Destination.CURSOR);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(s("bucket", 1)), result.grid());
        assertEquals(s("cake", 1), result.cursor());
    }

    @Test void exactToolWearReplacesToolWithoutSpendingInventorySpace() {
        var result = CraftingTakePlan.plan("", resource -> resource.startsWith("tool") ? 1 : 64,
                List.of(s("stone", 64)), List.of(new Access<String>(true, resource -> resource.startsWith("tool") ? 1 : 64)),
                order(1), order(1), List.of(s("tool:damage=4", 1), s("material", 1)),
                List.of(s("tool:damage=5", 1), empty()), empty(), s("output", 1), Destination.CURSOR);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(s("tool:damage=5", 1), empty()), result.grid());
        assertEquals(List.of(s("stone", 64)), result.inventory());
        assertEquals(s("output", 1), result.cursor());
    }

    @Test void stackedInputsRequireSeparateRemainderRoom() {
        var grid = List.of(s("filled", 2));
        var result = plan(List.of(s("stone", 64)), grid, List.of(s("bottle", 1)), empty(), s("output", 1), Destination.CURSOR);
        assertEquals(Status.REMAINDER_FULL, result.status());
        assertEquals(grid, result.grid());
        assertEquals(empty(), result.cursor());
    }

    @Test void outputCannotSpendCapacityReservedForRemainders() {
        var result = plan(List.of(empty()), List.of(s("filled", 2)), List.of(s("bottle", 1)),
                empty(), s("output", 1), Destination.INVENTORY);
        assertEquals(Status.REMAINDER_FULL, result.status());
        assertEquals(List.of(empty()), result.inventory());
    }

    @Test void returnsMergeInGridAndEmptyShapedCellsStayEmpty() {
        var result = plan(List.of(s("stone", 64)), List.of(empty(), s("tool", 1), empty()),
                List.of(empty(), s("tool", 1), empty()), empty(), s("output", 1), Destination.CURSOR);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(empty(), s("tool", 1), empty()), result.grid());
    }

    @Test void cursorAllStopsBeforePartialResultOrVariantMismatch() {
        assertEquals(Status.READY, plan(List.of(), List.of(s("log", 1)), List.of(empty()), s("plank", 60),
                s("plank", 4), Destination.CURSOR).status());
        assertEquals(Status.OUTPUT_FULL, plan(List.of(), List.of(s("log", 1)), List.of(empty()), s("plank", 61),
                s("plank", 4), Destination.CURSOR).status());
        assertEquals(Status.OUTPUT_FULL, plan(List.of(), List.of(s("log", 1)), List.of(empty()), s("named_plank", 1),
                s("plank", 4), Destination.CURSOR).status());
    }

    @Test void multipleReturnsCompeteForSameRemainingSpace() {
        var result = plan(List.of(s("bucket", 63)), List.of(s("filled", 2), s("filled", 2)),
                List.of(s("bucket", 1), s("bucket", 1)), empty(), s("output", 1), Destination.CURSOR);
        assertEquals(Status.REMAINDER_FULL, result.status());
        assertEquals(List.of(s("bucket", 63)), result.inventory());
    }

    @Test void lockedSlotsCannotReceiveOutputOrReturns() {
        var result = CraftingTakePlan.plan("", resource -> 64, List.of(empty()),
                List.of(new Access<String>(false, resource -> 0)), order(1), order(1), List.of(s("log", 1)),
                List.of(empty()), empty(), s("plank", 4), Destination.INVENTORY);
        assertEquals(Status.OUTPUT_FULL, result.status());
    }

    @Test void malformedOrdersAndRemainderOverflowRefuseWithoutMutation() {
        var inventory = List.of(empty(), empty());
        assertEquals(Status.INVALID, CraftingTakePlan.plan("", resource -> 64, inventory, access(2), List.of(0, 0), order(2),
                List.of(s("log", 1)), List.of(empty()), empty(), s("plank", 4), Destination.INVENTORY).status());
        assertEquals(Status.REMAINDER_FULL, plan(inventory, List.of(s("tool", 64)), List.of(s("tool", 2)),
                empty(), s("output", 1), Destination.CURSOR).status());
        assertEquals(Status.OUTPUT_FULL, plan(inventory, List.of(s("log", 1)), List.of(empty()), s("plank", Integer.MAX_VALUE),
                s("plank", 4), Destination.CURSOR).status());
    }

    @Test void randomizedTakesConserveEveryExactResourceIncludingReturns() {
        var random = new Random(224634);
        for (int trial = 0; trial < 1000; trial++) {
            var inventory = new ArrayList<Stack<String>>();
            for (int slot = 0; slot < 6; slot++) {
                inventory.add(random.nextBoolean() ? empty() : s("r" + random.nextInt(4), 1 + random.nextInt(64)));
            }
            var grid = List.of(s("r0", 1 + random.nextInt(12)), s("r1", 1 + random.nextInt(12)), empty());
            var returns = List.of(random.nextBoolean() ? empty() : s("bottle", 1), random.nextBoolean() ? empty() : s("r1", 1), empty());
            var original = List.copyOf(inventory);
            var result = plan(inventory, grid, returns, empty(), s("output", 4),
                    random.nextBoolean() ? Destination.CURSOR : Destination.INVENTORY);
            assertEquals(original, inventory);
            if (result.status() != Status.READY) {
                assertEquals(original, result.inventory());
                assertEquals(grid, result.grid());
                assertEquals(empty(), result.cursor());
                continue;
            }
            Map<String, Integer> expected = totals(original, grid, List.of());
            for (var input : grid) if (input.count() > 0) expected.merge(input.resource(), -1, Integer::sum);
            for (var remainder : returns) if (remainder.count() > 0) expected.merge(remainder.resource(), remainder.count(), Integer::sum);
            expected.merge("output", 4, Integer::sum);
            expected.values().removeIf(count -> count == 0);
            assertEquals(expected, totals(result.inventory(), result.grid(), List.of(result.cursor())));
            for (var stack : result.inventory()) assertTrue(stack.count() <= 64);
            for (var stack : result.grid()) assertTrue(stack.count() <= 64);
        }
    }

    @SafeVarargs private static Map<String, Integer> totals(List<Stack<String>>... lists) {
        Map<String, Integer> result = new HashMap<>();
        for (var list : lists) for (var stack : list) if (stack.count() > 0) result.merge(stack.resource(), stack.count(), Integer::sum);
        return result;
    }
}
