package nexi.core.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Stack;

/** Capacity check before a native result take; never writes caller-owned inventory or drops overflow. */
public final class CraftingTakePlan {
    private CraftingTakePlan() {}

    public enum Destination { INVENTORY, CURSOR }
    public enum Status { READY, OUTPUT_FULL, REMAINDER_FULL, INVALID }

    public record Plan<T>(Status status, List<Stack<T>> inventory, List<Stack<T>> grid, Stack<T> cursor) {
        public Plan {
            inventory = List.copyOf(inventory);
            grid = List.copyOf(grid);
        }
    }

    public static <T> Plan<T> plan(T empty, ToIntFunction<T> maximum, List<Stack<T>> inventory,
            List<Access<T>> access, List<Integer> outputOrder, List<Integer> returnOrder, List<Stack<T>> grid,
            List<Stack<T>> remainders, Stack<T> cursor, Stack<T> output, Destination destination) {
        if (inventory.size() != access.size() || grid.size() != remainders.size() || output.count() < 1
                || output.count() > maximum.applyAsInt(output.resource()) || !order(outputOrder, inventory.size())
                || !order(returnOrder, inventory.size())) {
            return new Plan<>(Status.INVALID, inventory, grid, cursor);
        }
        var nextInventory = new ArrayList<>(inventory);
        var nextGrid = new ArrayList<>(grid);
        Stack<T> nextCursor = cursor;
        if (destination == Destination.CURSOR) {
            if (cursor.count() > 0 && !cursor.resource().equals(output.resource())
                    || (long) cursor.count() + output.count() > maximum.applyAsInt(output.resource())) {
                return new Plan<>(Status.OUTPUT_FULL, inventory, grid, cursor);
            }
            nextCursor = new Stack<>(output.resource(), cursor.count() + output.count());
        } else if (!insert(nextInventory, access, outputOrder, output, true)) {
            return new Plan<>(Status.OUTPUT_FULL, inventory, grid, cursor);
        }
        for (int index = 0; index < grid.size(); index++) {
            Stack<T> input = grid.get(index);
            Stack<T> remainder = remainders.get(index);
            Stack<T> rest = input.count() <= 1 ? new Stack<>(empty, 0) : new Stack<>(input.resource(), input.count() - 1);
            if (remainder.count() > 0) {
                if (rest.count() == 0 || rest.resource().equals(remainder.resource())) {
                    long count = (long) rest.count() + remainder.count();
                    if (count > maximum.applyAsInt(remainder.resource())) {
                        return new Plan<>(Status.REMAINDER_FULL, inventory, grid, cursor);
                    }
                    rest = new Stack<>(remainder.resource(), (int) count);
                } else if (!insert(nextInventory, access, returnOrder, remainder, false)) {
                    return new Plan<>(Status.REMAINDER_FULL, inventory, grid, cursor);
                }
            }
            nextGrid.set(index, rest);
        }
        return new Plan<>(Status.READY, nextInventory, nextGrid, nextCursor);
    }

    private static boolean order(List<Integer> order, int size) {
        return order.size() == size && order.stream().distinct().count() == size
                && order.stream().allMatch(index -> index >= 0 && index < size);
    }

    private static <T> boolean insert(List<Stack<T>> slots, List<Access<T>> access, List<Integer> order, Stack<T> stack,
            boolean singleEmpty) {
        int remaining = stack.count();
        for (int pass = 0; pass < 2; pass++) {
            for (int index : order) {
                Stack<T> old = slots.get(index);
                if (pass == 0 ? old.count() == 0 || !old.resource().equals(stack.resource()) : old.count() != 0) continue;
                int amount = Math.min(remaining, Math.max(0, access.get(index).capacity().applyAsInt(stack.resource()) - old.count()));
                slots.set(index, new Stack<>(stack.resource(), old.count() + amount));
                remaining -= amount;
                if (remaining == 0) return true;
                // Vanilla quickMoveStack stops after its first accepted empty slot. Combining multiple
                // small empty slots here would approve a partial native move that drops the excess.
                if (pass == 1 && singleEmpty && amount > 0) return false;
            }
        }
        return false;
    }
}
