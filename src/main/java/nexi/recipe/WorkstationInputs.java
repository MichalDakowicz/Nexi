package nexi.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.CraftingFillPlan;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Stack;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.SingleInputFillPlan;
import nexi.recipe.CraftingTransfer.Prepared;
import nexi.recipe.CraftingTransfer.Status;

/** Snapshot-only movement shared by workstation handlers. Virtual network sources cannot receive returns. */
final class WorkstationInputs {
    private WorkstationInputs() {}

    static WorkstationTransfers.Plan prepare(Player player, List<Slot> sources, List<Supply<ItemResource>> network,
            List<Slot> inputs, List<Slot> excluded, List<Optional<Predicate<ItemResource>>> targets, int sets) {
        if (sets != 0 && sets != 1 && sets != 64) return WorkstationTransfers.failed(Status.UNSUPPORTED_RECIPE);
        var seen = new java.util.IdentityHashMap<net.minecraft.world.Container, java.util.Set<Integer>>();
        var physical = sources.stream().filter(slot -> excluded.stream().noneMatch(other ->
                        other.container == slot.container && other.getSlotIndex() == slot.getSlotIndex()))
                .filter(slot -> seen.computeIfAbsent(slot.container, ignored -> new java.util.HashSet<>())
                        .add(slot.getSlotIndex())).toList();
        var slots = new ArrayList<>(physical);
        slots.addAll(inputs);
        var before = slots.stream().map(slot -> slot.getItem().copy()).toList();
        var inventory = new ArrayList<>(physical.stream().map(WorkstationInputs::stack).toList());
        var access = new ArrayList<>(physical.stream().map(slot -> new Access<ItemResource>(
                slot.isActive() && slot.mayPickup(player), resource -> slot.isActive() && slot.mayPlace(resource.toStack())
                        ? slot.getMaxStackSize(resource.toStack()) : 0)).toList());
        for (var supply : network) {
            // Keep real source counts for alternative ranking, even though one physical fill is at most
            // 64. Capping both network variants at 64 would discard the user's most-stocked preference.
            inventory.add(new Stack<>(supply.resource(), supply.count()));
            access.add(new Access<>(true, ignored -> 0));
        }
        var grid = inputs.stream().map(WorkstationInputs::stack).toList();
        var plan = inputs.size() == 1 && targets.getFirst().isPresent()
                ? SingleInputFillPlan.plan(ItemResource.EMPTY, ItemResource::getMaxStackSize, inventory, access,
                        grid.getFirst(), targets.getFirst().get(), sets)
                : sets == 64 ? CraftingFillPlan.maximum(ItemResource.EMPTY, ItemResource::getMaxStackSize,
                inventory, access, grid, targets) : CraftingFillPlan.plan(ItemResource.EMPTY, ItemResource::getMaxStackSize,
                inventory, access, grid, targets, 1, sets == 0);
        if (plan.status() != CraftingFillPlan.Status.READY) {
            return WorkstationTransfers.failed(plan.status() == CraftingFillPlan.Status.INVENTORY_FULL
                    ? Status.INVENTORY_FULL : Status.MISSING_INPUTS);
        }
        var after = new ArrayList<ItemStack>();
        plan.inventory().subList(0, physical.size()).forEach(stack -> after.add(stack.resource().toStack(stack.count())));
        plan.grid().forEach(stack -> after.add(stack.resource().toStack(stack.count())));
        for (int index = 0; index < slots.size(); index++) {
            var slot = slots.get(index);
            var old = before.get(index);
            var next = after.get(index);
            if (!ItemStack.matches(old, next) && (!slot.isActive() || !old.isEmpty() && !slot.mayPickup(player)
                    || !next.isEmpty() && (!slot.mayPlace(next) || next.getCount() > slot.getMaxStackSize(next)))) {
                return WorkstationTransfers.failed(Status.BLOCKED_SLOT);
            }
        }
        var withdrawals = new ArrayList<Supply<ItemResource>>();
        for (int index = 0; index < network.size(); index++) {
            int used = inventory.get(physical.size() + index).count() - plan.inventory().get(physical.size() + index).count();
            if (used > 0) withdrawals.add(new Supply<>(network.get(index).resource(), used));
        }
        return new WorkstationTransfers.Plan(new Prepared(Status.READY, slots, before, after, ItemStack.EMPTY), withdrawals);
    }

    private static Stack<ItemResource> stack(Slot slot) {
        return new Stack<>(ItemResource.of(slot.getItem()), slot.getItem().getCount());
    }
}
