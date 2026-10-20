package nexi.core.recipe;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Plan;
import nexi.core.recipe.CraftingFillPlan.Stack;

/** Input placement only. Fuel is exclusively user-managed and must never enter this planner's sources. */
public final class SingleInputFillPlan {
    private SingleInputFillPlan() {}

    public static <T> Plan<T> plan(T empty, ToIntFunction<T> maxStackSize, List<Stack<T>> inventory,
            List<Access<T>> access, Stack<T> input, Predicate<T> ingredient, int requestedSets) {
        if (requestedSets != 0 && requestedSets != 1 && requestedSets != 64) {
            throw new IllegalArgumentException("Invalid input quantity");
        }
        var grid = List.of(input);
        var targets = List.of(Optional.of(ingredient));
        return requestedSets == 64 ? CraftingFillPlan.maximum(empty, maxStackSize, inventory, access, grid, targets)
                : CraftingFillPlan.plan(empty, maxStackSize, inventory, access, grid, targets, 1, requestedSets == 0);
    }
}
