package nexi.core.recipe;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.function.Predicate;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Plan;
import nexi.core.recipe.CraftingFillPlan.Stack;
import nexi.core.recipe.CraftingFillPlan.Status;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CraftingFillPlanTest {
    @Test
    void fillOnePrefersMostStockedTagVariantAcrossSplitSlots() {
        var result = plan(List.of(stack("oak", 10), stack("birch", 7), stack("birch", 7)), List.of(empty()),
                List.of(Optional.of(item -> item.equals("oak") || item.equals("birch"))));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("birch", 1)), result.grid());
        assertEquals(stack("oak", 10), result.inventory().getFirst());
    }

    @Test
    void maximumPrefersMostStockEvenWhenBothVariantsCanFill64() {
        var result = CraftingFillPlan.maximum("", item -> 64,
                List.of(stack("oak", 64), stack("oak", 64), stack("birch", 64), stack("birch", 64), stack("birch", 64)),
                access(5), List.of(empty()), List.of(Optional.of(item -> !item.isEmpty())));
        assertEquals(List.of(stack("birch", 64)), result.grid());
    }

    @Test
    void ordinaryFillKeepsValidGridButExactOneRechoosesAbundantVariant() {
        var inventory = List.of(stack("birch", 64), empty());
        var targets = List.<Optional<Predicate<String>>>of(Optional.of(item -> item.equals("oak") || item.equals("birch")));
        var kept = plan(inventory, List.of(stack("oak", 12)), targets);
        assertEquals(List.of(stack("oak", 12)), kept.grid());
        var replaced = CraftingFillPlan.plan("", item -> 64, inventory, access(2), List.of(stack("oak", 12)), targets, 1, false);
        assertEquals(List.of(stack("birch", 1)), replaced.grid());
        assertEquals(List.of(stack("birch", 63), stack("oak", 12)), replaced.inventory());
    }

    @Test
    void abundanceRankingStillReservesExactVariantForOverlappingRequirement() {
        var result = CraftingFillPlan.maximum("", item -> 64, List.of(stack("oak", 64), stack("birch", 63)), access(2),
                List.of(empty(), empty()), List.of(Optional.of(item -> item.equals("oak") || item.equals("birch")), need("oak")));
        assertEquals(List.of(stack("birch", 63), stack("oak", 63)), result.grid());
    }

    @Test
    void lockedAbundantVariantCannotOutrankUsableStock() {
        var result = CraftingFillPlan.plan("", item -> 64, List.of(stack("oak", 64), stack("birch", 7)),
                List.of(new Access<>(false, item -> 0), new Access<>(true, item -> 64)), List.of(empty()),
                List.of(Optional.of(item -> item.equals("oak") || item.equals("birch"))));
        assertEquals(List.of(stack("birch", 1)), result.grid());
        assertEquals(List.of(stack("oak", 64), stack("birch", 6)), result.inventory());
    }

    @Test
    void maximumFillsWholeIngredientStacksAndUsesSharedCounts() {
        var result = CraftingFillPlan.maximum("", item -> 64,
                List.of(stack("iron", 64), stack("iron", 64)), access(2),
                List.of(empty(), empty()), List.of(need("iron"), need("iron")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("iron", 64), stack("iron", 64)), result.grid());
        assertEquals(List.of(empty(), empty()), result.inventory());
        var limited = CraftingFillPlan.maximum("", item -> 64, List.of(stack("iron", 31)), access(1),
                List.of(empty(), empty()), List.of(need("iron"), need("iron")));
        assertEquals(List.of(stack("iron", 15), stack("iron", 15)), limited.grid());
        assertEquals(List.of(stack("iron", 1)), limited.inventory());
    }

    @Test
    void maximumChoosesAbundantAlternativeWithoutMixingVariantsInOneSlot() {
        var result = CraftingFillPlan.maximum("", item -> 64,
                List.of(stack("oak", 1), stack("birch", 64)), access(2), List.of(empty()),
                List.of(Optional.of(item -> item.equals("oak") || item.equals("birch"))));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("birch", 64)), result.grid());
        var mixed = CraftingFillPlan.maximum("", item -> 64,
                List.of(stack("book:mending", 20), stack("book:sharpness", 30)), access(2), List.of(empty()),
                List.of(Optional.of(item -> item.startsWith("book:"))));
        assertEquals(List.of(stack("book:sharpness", 30)), mixed.grid());
    }

    @Test
    void maximumRespectsUnstackableIngredientLimit() {
        var result = CraftingFillPlan.maximum("", item -> item.equals("tool") ? 1 : 64,
                List.of(stack("tool", 1), stack("iron", 64)), access(2), List.of(empty(), empty()),
                List.of(need("tool"), need("iron")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("tool", 1), stack("iron", 1)), result.grid());
    }

    @Test
    void exactOneReducesExistingGridAndReturnsExcessOrFailsWithoutMutation() {
        var result = CraftingFillPlan.plan("", item -> 64, List.of(empty()), access(1),
                List.of(stack("iron", 64)), List.of(need("iron")), 1, false);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("iron", 1)), result.grid());
        assertEquals(List.of(stack("iron", 63)), result.inventory());
        var full = CraftingFillPlan.plan("", item -> 64, List.of(stack("book", 64)), access(1),
                List.of(stack("iron", 64)), List.of(need("iron")), 1, false);
        assertEquals(Status.INVENTORY_FULL, full.status());
        assertEquals(List.of(stack("iron", 64)), full.grid());
        assertThrows(IllegalArgumentException.class, () -> CraftingFillPlan.plan("", item -> 64,
                List.of(empty()), access(1), List.of(empty()), List.of(need("iron")), 65, false));
    }

    @Test
    void randomizedMaximumPlansConserveResourcesAndKeepUniformSlotQuantities() {
        var random = new Random(641083);
        for (int sample = 0; sample < 250; sample++) {
            List<Stack<String>> inventory = List.of(stack("oak", random.nextInt(65)),
                    stack("birch", random.nextInt(65)), empty());
            List<Stack<String>> grid = List.of(stack("oak", random.nextInt(65)), empty());
            List<Optional<Predicate<String>>> targets = List.of(Optional.of(item -> !item.isEmpty()), need("oak"));
            var result = CraftingFillPlan.maximum("", item -> 64, inventory, access(3), grid, targets);
            assertEquals(totals(inventory, grid), totals(result.inventory(), result.grid()));
            if (result.status() == Status.READY) {
                assertEquals(result.grid().get(0).count(), result.grid().get(1).count());
                assertTrue(result.grid().get(0).count() >= 1 && result.grid().get(0).count() <= 64);
                assertEquals("oak", result.grid().get(1).resource());
            }
        }
    }

    private static Stack<String> stack(String item, int count) { return new Stack<>(item, count); }
    private static Stack<String> empty() { return stack("", 0); }
    private static Optional<Predicate<String>> need(String item) { return Optional.of(item::equals); }
    private static List<Access<String>> access(int count) {
        return java.util.stream.IntStream.range(0, count).mapToObj(ignored -> new Access<String>(true, item -> 64)).toList();
    }
    private static Plan<String> plan(List<Stack<String>> inventory, List<Stack<String>> grid,
            List<Optional<Predicate<String>>> targets) {
        return CraftingFillPlan.plan("", item -> 64, inventory, access(inventory.size()), grid, targets);
    }

    @Test
    void fillsOneSetAndKeepsShapedHolesAndUnrelatedItems() {
        var result = plan(List.of(stack("iron", 16), stack("book", 1)),
                List.of(empty(), empty(), empty(), empty()), List.of(need("iron"), Optional.empty(), Optional.empty(), need("iron")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("iron", 14), stack("book", 1)), result.inventory());
        assertEquals(List.of(stack("iron", 1), empty(), empty(), stack("iron", 1)), result.grid());
    }

    @Test
    void retainsExistingMatchingStacksWithoutNeedingEmptyInventory() {
        var result = plan(List.of(stack("book", 64)), List.of(stack("iron", 32)), List.of(need("iron")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("iron", 32)), result.grid());
        assertEquals(List.of(stack("book", 64)), result.inventory());
    }

    @Test
    void fullEqualGridStacksCannotBecomeOverfullThroughSharedAllocation() {
        var result = plan(List.of(stack("book", 64)), List.of(stack("iron", 64), stack("iron", 64)),
                List.of(need("iron"), need("iron")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("iron", 64), stack("iron", 64)), result.grid());
    }

    @Test
    void movesDisplacedGridIngredientAndUsesInventorySpaceFreedByFill() {
        var result = plan(List.of(stack("iron", 1)), List.of(stack("book", 1), stack("iron", 1)),
                List.of(need("iron"), need("iron")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("book", 1)), result.inventory());
        assertEquals(List.of(stack("iron", 1), stack("iron", 1)), result.grid());
    }

    @Test
    void missingAndOverflowPlansReturnOriginalSnapshots() {
        var inventory = List.of(stack("iron", 64));
        var grid = List.of(stack("book", 1));
        var full = plan(inventory, grid, List.of(need("iron")));
        assertEquals(Status.INVENTORY_FULL, full.status());
        assertEquals(inventory, full.inventory());
        assertEquals(grid, full.grid());
        var missing = plan(inventory, grid, List.of(need("gold")));
        assertEquals(Status.MISSING_INPUTS, missing.status());
        assertEquals(List.of(0), missing.missingSlots());
        assertEquals(inventory, missing.inventory());
        assertEquals(grid, missing.grid());
    }

    @Test
    void componentVariantsCannotMergeWhenReturningDisplacedInputs() {
        var result = plan(List.of(stack("water_potion", 63), stack("iron", 64)),
                List.of(stack("healing_potion", 1)), List.of(need("iron")));
        assertEquals(Status.INVENTORY_FULL, result.status());
    }

    @Test
    void displacedStackSplitsAcrossExactVariantCapacity() {
        var result = plan(List.of(stack("book", 63), empty(), stack("iron", 2)),
                List.of(stack("book", 64)), List.of(need("iron")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("book", 64), stack("book", 63), stack("iron", 1)), result.inventory());
    }

    @Test
    void broadInputCanBeReassignedAroundExactInput() {
        var result = plan(List.of(stack("oak", 1), stack("birch", 1)), List.of(empty(), empty()),
                List.of(Optional.of(item -> item.equals("oak") || item.equals("birch")), need("oak")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("birch", 1), stack("oak", 1)), result.grid());
    }

    @Test
    void lockedInventoryIsNeitherSourceNorReturnDestination() {
        var inventory = List.of(stack("iron", 64));
        var access = List.of(new Access<String>(false, item -> 0));
        var missing = CraftingFillPlan.plan("", item -> 64, inventory, access, List.of(empty()), List.of(need("iron")));
        assertEquals(Status.MISSING_INPUTS, missing.status());
        var blockedReturn = CraftingFillPlan.plan("", item -> 64, inventory, access,
                List.of(stack("book", 1), stack("iron", 2)), List.of(need("iron"), Optional.empty()));
        assertEquals(Status.INVENTORY_FULL, blockedReturn.status());
    }

    @Test
    void randomPlansConserveEveryExactResourceAndRespectSlots() {
        var random = new Random(81645);
        String[] resources = {"iron", "oak", "birch", "book:sharpness", "book:mending"};
        for (int sample = 0; sample < 2000; sample++) {
            List<Stack<String>> inventory = new ArrayList<>();
            List<Stack<String>> grid = new ArrayList<>();
            List<Optional<Predicate<String>>> targets = new ArrayList<>();
            for (int slot = 0; slot < 8; slot++) {
                inventory.add(random.nextBoolean() ? empty() : stack(resources[random.nextInt(resources.length)], 1 + random.nextInt(64)));
            }
            for (int slot = 0; slot < 9; slot++) {
                grid.add(random.nextBoolean() ? empty() : stack(resources[random.nextInt(resources.length)], 1 + random.nextInt(64)));
                targets.add(random.nextInt(3) == 0 ? Optional.empty() : random.nextBoolean()
                        ? need(resources[random.nextInt(resources.length)]) : Optional.of(item -> !item.startsWith("book:")));
            }
            var originalInventory = List.copyOf(inventory);
            var originalGrid = List.copyOf(grid);
            var result = plan(inventory, grid, targets);
            assertEquals(originalInventory, inventory);
            assertEquals(originalGrid, grid);
            assertEquals(totals(inventory, grid), totals(result.inventory(), result.grid()));
            if (result.status() == Status.READY) {
                for (int slot = 0; slot < grid.size(); slot++) {
                    var filled = result.grid().get(slot);
                    if (targets.get(slot).isEmpty()) {
                        assertEquals(0, filled.count());
                    } else {
                        assertTrue(filled.count() > 0 && filled.count() <= 64);
                        assertTrue(targets.get(slot).get().test(filled.resource()));
                    }
                }
                assertTrue(result.inventory().stream().allMatch(stack -> stack.count() <= 64));
            } else {
                assertEquals(inventory, result.inventory());
                assertEquals(grid, result.grid());
            }
        }
    }

    private static Map<String, Integer> totals(List<Stack<String>> inventory, List<Stack<String>> grid) {
        Map<String, Integer> counts = new HashMap<>();
        java.util.stream.Stream.concat(inventory.stream(), grid.stream()).filter(stack -> stack.count() > 0)
                .forEach(stack -> counts.merge(stack.resource(), stack.count(), Integer::sum));
        return counts;
    }
}
