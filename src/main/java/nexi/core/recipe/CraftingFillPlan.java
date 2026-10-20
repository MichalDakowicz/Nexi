package nexi.core.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/** Pure fill-one simulation. No caller-owned slot changes until every ingredient and returned stack fits. */
public final class CraftingFillPlan {
    private CraftingFillPlan() {}

    public record Stack<T>(T resource, int count) {
        public Stack {
            if (count < 0) {
                throw new IllegalArgumentException("Negative stack");
            }
        }
    }

    public record Access<T>(boolean extract, ToIntFunction<T> capacity) {}

    public enum Status { READY, MISSING_INPUTS, INVENTORY_FULL }

    public record Plan<T>(Status status, List<Stack<T>> inventory, List<Stack<T>> grid, List<Integer> missingSlots) {
        public Plan {
            inventory = List.copyOf(inventory);
            grid = List.copyOf(grid);
            missingSlots = List.copyOf(missingSlots);
        }
    }

    public static <T> Plan<T> plan(T empty, ToIntFunction<T> maxStackSize, List<Stack<T>> inventory, List<Access<T>> access,
            List<Stack<T>> grid, List<Optional<Predicate<T>>> targets) {
        return plan(empty, maxStackSize, inventory, access, grid, targets, 1, true);
    }

    public static <T> Plan<T> maximum(T empty, ToIntFunction<T> maxStackSize, List<Stack<T>> inventory,
            List<Access<T>> access, List<Stack<T>> grid, List<Optional<Predicate<T>>> targets) {
        Plan<T> last = null;
        // A bounded descending search also handles inventory-space failures: returning displaced stacks
        // is not monotonic with batch size, since larger fills can free an entire source inventory slot.
        for (int sets = 64; sets >= 1; sets--) {
            last = plan(empty, maxStackSize, inventory, access, grid, targets, sets, false);
            if (last.status() == Status.READY) {
                return last;
            }
        }
        return last;
    }

    public static <T> Plan<T> plan(T empty, ToIntFunction<T> maxStackSize, List<Stack<T>> inventory, List<Access<T>> access,
            List<Stack<T>> grid, List<Optional<Predicate<T>>> targets, int sets, boolean preserveExisting) {
        if (sets < 1 || sets > 64) {
            throw new IllegalArgumentException("Crafting sets must be between 1 and 64");
        }
        if (inventory.size() != access.size() || grid.size() != targets.size() || grid.size() > 9) {
            throw new IllegalArgumentException("Invalid crafting slot layout");
        }
        boolean alreadyFilled = preserveExisting;
        for (int slot = 0; alreadyFilled && slot < grid.size(); slot++) {
            var target = targets.get(slot);
            var current = grid.get(slot);
            alreadyFilled = target.isEmpty() ? current.count() == 0
                    : current.count() >= sets && target.get().test(current.resource());
        }
        if (alreadyFilled) return new Plan<>(Status.READY, inventory, grid, List.of());
        List<IngredientAllocation.Supply<T>> supplies = new ArrayList<>();
        grid.forEach(stack -> supplies.add(new IngredientAllocation.Supply<>(stack.resource(), stack.count())));
        for (int slot = 0; slot < inventory.size(); slot++) {
            Stack<T> stack = inventory.get(slot);
            supplies.add(new IngredientAllocation.Supply<>(stack.resource(), access.get(slot).extract() ? stack.count() : 0));
        }
        List<Integer> targetSlots = new ArrayList<>();
        List<IngredientAllocation.Demand<T>> demands = new ArrayList<>();
        for (int slot = 0; slot < targets.size(); slot++) {
            if (targets.get(slot).isPresent()) {
                targetSlots.add(slot);
                demands.add(new IngredientAllocation.Demand<>(targets.get(slot).get(), 1));
            }
        }
        // A physical grid slot cannot hold a mixture of component variants. Match complete batches per
        // exact resource, not raw item quantities, so a stack of water and one of healing never combine.
        // Rank tag/alternative choices by total eligible exact-resource stock, not the first inventory
        // slot or network row. Residual matching still reserves scarce inputs for narrower predicates.
        List<IngredientAllocation.Supply<T>> batches = StockPreference.mostFirst(supplies).stream().map(supply ->
                new IngredientAllocation.Supply<>(supply.resource(), maxStackSize.applyAsInt(supply.resource()) < sets
                        ? 0 : supply.count() / sets)).toList();
        var allocation = IngredientAllocation.allocate(batches, demands);
        if (!allocation.complete()) {
            List<Integer> missing = new ArrayList<>();
            for (int demand = 0; demand < demands.size(); demand++) {
                if (allocation.missing().get(demand) > 0) {
                    missing.add(targetSlots.get(demand));
                }
            }
            return new Plan<>(Status.MISSING_INPUTS, inventory, grid, missing);
        }
        int[] used = new int[supplies.size()];
        List<Stack<T>> nextGrid = new ArrayList<>();
        grid.forEach(ignored -> nextGrid.add(new Stack<>(empty, 0)));
        for (int demand = 0; demand < demands.size(); demand++) {
            for (int batch = 0; batch < batches.size(); batch++) {
                if (allocation.taken().get(demand).get(batch) > 0) {
                    T resource = batches.get(batch).resource();
                    nextGrid.set(targetSlots.get(demand), new Stack<>(resource, sets));
                    int remaining = sets;
                    for (int supply = 0; supply < supplies.size() && remaining > 0; supply++) {
                        var available = supplies.get(supply);
                        if (available.resource().equals(resource)) {
                            int taken = Math.min(remaining, available.count() - used[supply]);
                            used[supply] += taken;
                            remaining -= taken;
                        }
                    }
                }
            }
        }
        return finish(empty, maxStackSize, inventory, access, grid, used, nextGrid, preserveExisting);
    }

    private static <T> Plan<T> finish(T empty, ToIntFunction<T> maxStackSize, List<Stack<T>> inventory,
            List<Access<T>> access, List<Stack<T>> grid, int[] used, List<Stack<T>> nextGrid, boolean preserveExisting) {
        List<Stack<T>> nextInventory = new ArrayList<>();
        for (int slot = 0; slot < inventory.size(); slot++) {
            Stack<T> stack = inventory.get(slot);
            int remaining = stack.count() - used[grid.size() + slot];
            nextInventory.add(new Stack<>(remaining == 0 ? empty : stack.resource(), remaining));
        }
        for (int slot = 0; slot < grid.size(); slot++) {
            Stack<T> original = grid.get(slot);
            int remaining = original.count() - used[slot];
            Stack<T> target = nextGrid.get(slot);
            if (preserveExisting && remaining > 0 && target.count() > 0 && target.resource().equals(original.resource())) {
                // Preserve matching stacks in place. Clearing the entire grid first needlessly requires
                // empty inventory slots, and can reject a harmless fill when inventory is already full.
                int retained = Math.min(remaining, Math.max(0, maxStackSize.applyAsInt(original.resource()) - target.count()));
                nextGrid.set(slot, new Stack<>(original.resource(), target.count() + retained));
                remaining -= retained;
            }
            // Residual matching may have supplied two equal targets from one original stack. Restore
            // any excess to another matching grid cell before inventory; otherwise two full input stacks
            // can become 63/65 and falsely report overflow despite an unchanged valid arrangement.
            for (int targetSlot = 0; preserveExisting && targetSlot < nextGrid.size() && remaining > 0; targetSlot++) {
                Stack<T> other = nextGrid.get(targetSlot);
                if (other.count() > 0 && other.resource().equals(original.resource())) {
                    int retained = Math.min(remaining, Math.max(0, maxStackSize.applyAsInt(original.resource()) - other.count()));
                    nextGrid.set(targetSlot, new Stack<>(original.resource(), other.count() + retained));
                    remaining -= retained;
                }
            }
            for (int pass = 0; pass < 2 && remaining > 0; pass++) {
                for (int inventorySlot = 0; inventorySlot < nextInventory.size() && remaining > 0; inventorySlot++) {
                    Stack<T> existing = nextInventory.get(inventorySlot);
                    if ((pass == 0 ? existing.count() > 0 : existing.count() == 0)
                            && (existing.count() == 0 || existing.resource().equals(original.resource()))) {
                        int capacity = Math.max(0, access.get(inventorySlot).capacity().applyAsInt(original.resource()));
                        int moved = Math.min(remaining, Math.max(0, capacity - existing.count()));
                        if (moved > 0) {
                            nextInventory.set(inventorySlot, new Stack<>(original.resource(), existing.count() + moved));
                            remaining -= moved;
                        }
                    }
                }
            }
            if (remaining > 0) {
                return new Plan<>(Status.INVENTORY_FULL, inventory, grid, List.of());
            }
        }
        return new Plan<>(Status.READY, nextInventory, nextGrid, List.of());
    }
}
