package nexi.core.recipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Stack;
import nexi.core.recipe.CraftingFillPlan.Status;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SingleInputFillPlanTest {
    @Test
    void networkAbundanceOver64StillChoosesLargestStockAndOnlyBorrowsOne() {
        var result = SingleInputFillPlan.plan("", ignored -> 64,
                List.of(stack("oak", 80), stack("birch", 4000)),
                List.of(new Access<String>(true, ignored -> 0), new Access<String>(true, ignored -> 0)),
                empty(), resource -> resource.equals("oak") || resource.equals("birch"), 1);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("birch", 1)), result.grid());
        assertEquals(List.of(stack("oak", 80), stack("birch", 3999)), result.inventory());
    }
    private static Stack<String> stack(String resource, int count) { return new Stack<>(resource, count); }
    private static Stack<String> empty() { return stack("", 0); }
    private static CraftingFillPlan.Plan<String> plan(List<Stack<String>> inventory, Stack<String> input,
            String ingredient, int sets) {
        return SingleInputFillPlan.plan("", ignored -> 64, inventory,
                inventory.stream().map(ignored -> new Access<String>(true, resource -> 64)).toList(),
                input, ingredient::equals, sets);
    }

    @Test
    void fillNeedsNoFuelAndLeavesBurnableInventoryAlone() {
        var result = plan(List.of(stack("iron", 4), stack("valuable_wood", 8)), empty(), "iron", 1);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("iron", 1)), result.grid());
        assertEquals(List.of(stack("iron", 3), stack("valuable_wood", 8)), result.inventory());
    }

    @Test
    void maximumDoesNotReserveBurnableInputsAsFuel() {
        var result = plan(List.of(stack("log", 64)), empty(), "log", 64);
        assertEquals(List.of(stack("log", 64)), result.grid());
        assertEquals(List.of(empty()), result.inventory());
    }

    @Test
    void exactOneReturnsExcessInput() {
        var result = plan(List.of(empty()), stack("iron", 32), "iron", 1);
        assertEquals(List.of(stack("iron", 1)), result.grid());
        assertEquals(List.of(stack("iron", 31)), result.inventory());
    }

    @Test
    void ordinaryFillPreservesExistingQuantityWithoutFuel() {
        var result = plan(List.of(empty()), stack("iron", 32), "iron", 0);
        assertEquals(List.of(stack("iron", 32)), result.grid());
        assertEquals(List.of(empty()), result.inventory());
    }

    @Test
    void componentMismatchFailsWithoutMutation() {
        var inventory = List.of(stack("ore:wrong", 20), stack("coal", 8));
        var result = plan(inventory, empty(), "ore:exact", 1);
        assertEquals(Status.MISSING_INPUTS, result.status());
        assertEquals(inventory, result.inventory());
        assertEquals(List.of(empty()), result.grid());
    }

    @Test
    void fullInventoryRejectsDisplacedInput() {
        var inventory = List.of(stack("iron", 64), stack("coal", 64));
        var result = plan(inventory, stack("dirt", 1), "iron", 1);
        assertEquals(Status.INVENTORY_FULL, result.status());
        assertEquals(inventory, result.inventory());
        assertEquals(List.of(stack("dirt", 1)), result.grid());
    }

    @Test
    void lockedStockCannotBeTaken() {
        var result = SingleInputFillPlan.plan("", ignored -> 64, List.of(stack("iron", 64)),
                List.of(new Access<String>(false, ignored -> 64)), empty(), "iron"::equals, 64);
        assertEquals(Status.MISSING_INPUTS, result.status());
    }

    @Test
    void virtualNetworkSourcesCannotReceiveDisplacedItems() {
        var result = SingleInputFillPlan.plan("", ignored -> 64, List.of(stack("iron", 64)),
                List.of(new Access<String>(true, ignored -> 0)), stack("dirt", 1), "iron"::equals, 64);
        assertEquals(Status.INVENTORY_FULL, result.status());
        assertEquals(List.of(stack("iron", 64)), result.inventory());
    }

    @Test
    void networkOnlyExactOneBorrowsOneAndLeavesRemainderVirtual() {
        var result = SingleInputFillPlan.plan("", ignored -> 64, List.of(stack("iron", 64)),
                List.of(new Access<String>(true, ignored -> 0)), empty(), "iron"::equals, 1);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("iron", 1)), result.grid());
        assertEquals(List.of(stack("iron", 63)), result.inventory());
    }

    @Test
    void maximumCombinesLocalAndNetworkExactResources() {
        var result = SingleInputFillPlan.plan("", ignored -> 64,
                List.of(stack("iron", 7), stack("iron", 20), stack("iron:other", 64)),
                List.of(new Access<String>(true, ignored -> 64), new Access<String>(true, ignored -> 0),
                        new Access<String>(true, ignored -> 0)), stack("iron", 3), "iron"::equals, 64);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("iron", 30)), result.grid());
        assertEquals(List.of(empty(), empty(), stack("iron:other", 64)), result.inventory());
    }

    @Test
    void switchedInputReturnsToPhysicalSlotWhileNetworkOnlySuppliesNewInput() {
        var result = SingleInputFillPlan.plan("", ignored -> 64, List.of(empty(), stack("iron", 64)),
                List.of(new Access<String>(true, ignored -> 64), new Access<String>(true, ignored -> 0)),
                stack("gold", 5), "iron"::equals, 1);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("gold", 5), stack("iron", 63)), result.inventory());
        assertEquals(List.of(stack("iron", 1)), result.grid());
    }

    @Test
    void randomizedInputPlansConserveEveryVariant() {
        var random = new Random(2001600);
        for (int sample = 0; sample < 300; sample++) {
            var inventory = List.of(stack("iron", random.nextInt(65)), stack("wood", random.nextInt(65)), empty());
            var input = stack("dirt", random.nextInt(3));
            var result = plan(inventory, input, "iron", 64);
            assertEquals(totals(inventory, List.of(input)), totals(result.inventory(), result.grid()));
            if (inventory.get(1).count() > 0) assertEquals(inventory.get(1), result.inventory().get(1));
            if (result.status() != Status.READY) {
                assertEquals(inventory, result.inventory());
                assertEquals(List.of(input), result.grid());
            }
        }
    }

    private static Map<String, Integer> totals(List<Stack<String>> inventory, List<Stack<String>> grid) {
        var counts = new HashMap<String, Integer>();
        java.util.stream.Stream.concat(inventory.stream(), grid.stream()).filter(stack -> stack.count() > 0)
                .forEach(stack -> counts.merge(stack.resource(), stack.count(), Integer::sum));
        return counts;
    }
}
