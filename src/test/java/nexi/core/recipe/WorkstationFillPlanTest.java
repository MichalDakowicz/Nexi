package nexi.core.recipe;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Stack;
import nexi.core.recipe.CraftingFillPlan.Status;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Three-input allocation regressions; native smithing assembly and hooks still require game tests. */
class WorkstationFillPlanTest {
    private static Stack<String> stack(String resource, int count) { return new Stack<>(resource, count); }
    private static Stack<String> empty() { return stack("", 0); }
    private static int max(String resource) { return resource.startsWith("armor") || resource.equals("tool") ? 1 : 64; }
    private static Optional<Predicate<String>> need(String resource) { return Optional.of(resource::equals); }
    private static Access<String> physical() { return new Access<>(true, WorkstationFillPlanTest::max); }
    private static Access<String> network() { return new Access<>(true, ignored -> 0); }

    @Test
    void nonstackableExactBaseCapsMaximumAndLeavesOtherVariantUntouched() {
        var inventory = List.of(stack("template", 64), stack("armor:plain", 1), stack("armor:named", 1), stack("ingot", 64));
        var result = CraftingFillPlan.maximum("", WorkstationFillPlanTest::max, inventory,
                List.of(physical(), physical(), physical(), physical()), List.of(empty(), empty(), empty()),
                List.of(need("template"), need("armor:named"), need("ingot")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("template", 1), stack("armor:named", 1), stack("ingot", 1)), result.grid());
        assertEquals(List.of(stack("template", 63), stack("armor:plain", 1), empty(), stack("ingot", 63)), result.inventory());
    }

    @Test
    void optionalTemplateHoleReturnsPreviousTemplateWithoutShiftingBase() {
        var result = CraftingFillPlan.plan("", WorkstationFillPlanTest::max,
                List.of(empty(), stack("armor", 1), stack("ingot", 1)), List.of(physical(), physical(), physical()),
                List.of(stack("old_template", 2), empty(), empty()),
                List.of(Optional.empty(), need("armor"), need("ingot")));
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(empty(), stack("armor", 1), stack("ingot", 1)), result.grid());
        assertEquals(stack("old_template", 2), result.inventory().getFirst());
    }

    @Test
    void sharedVirtualResourceMustCoverBothTemplateAndAddition() {
        var targets = List.of(need("gem"), need("tool"), need("gem"));
        var result = CraftingFillPlan.maximum("", WorkstationFillPlanTest::max,
                List.of(stack("gem", 2), stack("tool", 1)), List.of(network(), network()),
                List.of(empty(), empty(), empty()), targets);
        assertEquals(Status.READY, result.status());
        assertEquals(List.of(stack("gem", 1), stack("tool", 1), stack("gem", 1)), result.grid());
        assertEquals(List.of(empty(), empty()), result.inventory());
        var missing = CraftingFillPlan.maximum("", WorkstationFillPlanTest::max,
                List.of(stack("gem", 1), stack("tool", 1)), List.of(network(), network()),
                List.of(empty(), empty(), empty()), targets);
        assertEquals(Status.MISSING_INPUTS, missing.status());
        assertEquals(List.of(stack("gem", 1), stack("tool", 1)), missing.inventory());
    }

    @Test
    void displacedBaseCannotDisappearIntoVirtualStockWhenInventoryFull() {
        var inventory = List.of(stack("stone", 64), stack("template", 2), stack("armor:new", 1), stack("ingot", 2));
        var grid = List.of(empty(), stack("armor:old", 1), empty());
        var result = CraftingFillPlan.maximum("", WorkstationFillPlanTest::max, inventory,
                List.of(physical(), network(), network(), network()), grid,
                List.of(need("template"), need("armor:new"), need("ingot")));
        assertEquals(Status.INVENTORY_FULL, result.status());
        assertEquals(inventory, result.inventory());
        assertEquals(grid, result.grid());
    }
}
