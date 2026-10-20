package nexi.recipe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.recipebook.PlaceRecipeHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.CraftingFillPlan;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Stack;

/** Shared client preview/server planning. Only ordinary vanilla crafting menus and static recipes opt in. */
public final class CraftingTransfer {
    private CraftingTransfer() {}

    public enum Status {
        READY, UNSUPPORTED_MENU, UNSUPPORTED_RECIPE, GRID_TOO_SMALL, CURSOR_OCCUPIED, BLOCKED_SLOT,
        MISSING_INPUTS, INVENTORY_FULL, OUTPUT_MISMATCH, STALE_MENU, UNAVAILABLE_CAPABILITY, RECIPE_LOCKED,
        MISSING_COOKING_INPUTS, OUTPUT_BLOCKED, WRONG_WORKSTATION, CRAFT_OUTPUT_FULL, CRAFT_REMAINDER_FULL;

        public String translationKey() {
            return "transfer.nexi." + this.name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public record Prepared(Status status, List<Slot> slots, List<ItemStack> before, List<ItemStack> after,
            ItemStack output) {
        public Prepared {
            slots = List.copyOf(slots);
            before = List.copyOf(before);
            after = List.copyOf(after);
        }

        public CraftingInput input(int width, int height) {
            return CraftingInput.of(width, height, this.after.subList(36, this.after.size()));
        }
    }

    public static Prepared failed(Status status) {
        return new Prepared(status, List.of(), List.of(), List.of(), ItemStack.EMPTY);
    }

    public static Prepared prepare(Player player, Recipe<?> recipe, ItemStack expectedOutput) {
        return prepare(player, recipe, expectedOutput, 0);
    }

    public static Prepared prepare(Player player, Recipe<?> recipe, ItemStack expectedOutput, int requestedSets) {
        return prepare(player, recipe, expectedOutput, requestedSets, false);
    }

    public static Prepared prepareForCraft(Player player, Recipe<?> recipe, ItemStack expectedOutput) {
        return prepare(player, recipe, expectedOutput, 0, true);
    }

    private static Prepared prepare(Player player, Recipe<?> recipe, ItemStack expectedOutput, int requestedSets,
            boolean outputCursor) {
        if (requestedSets != 0 && requestedSets != 1 && requestedSets != 64) {
            return failed(Status.UNSUPPORTED_RECIPE);
        }
        if (!outputCursor && WorkstationTransfers.handler(player.containerMenu) != null) {
            return WorkstationTransfers.prepare(player, recipe, expectedOutput, requestedSets);
        }
        var rawMenu = player.containerMenu;
        // Subclasses and arbitrary mod menus can own side effects or virtual inventories. They need an
        // explicit handler contract; accepting every AbstractCraftingMenu would silently bypass it.
        if (rawMenu.getClass() != InventoryMenu.class && rawMenu.getClass() != CraftingMenu.class) {
            return failed(Status.UNSUPPORTED_MENU);
        }
        if (!rawMenu.getCarried().isEmpty() && (!outputCursor
                || !ItemStack.isSameItemSameComponents(rawMenu.getCarried(), expectedOutput))) {
            return failed(Status.CURSOR_OCCUPIED);
        }
        if (recipe instanceof net.minecraft.world.item.crafting.AbstractCookingRecipe) {
            return failed(Status.WRONG_WORKSTATION);
        }
        if (recipe.getClass() != ShapedRecipe.class && recipe.getClass() != ShapelessRecipe.class) {
            return failed(Status.UNSUPPORTED_RECIPE);
        }
        var crafting = (CraftingRecipe) recipe;
        var menu = (AbstractCraftingMenu) rawMenu;
        int width = menu.getGridWidth();
        int height = menu.getGridHeight();
        var placement = recipe.placementInfo();
        if (placement.isImpossibleToPlace()) {
            return failed(Status.UNSUPPORTED_RECIPE);
        }
        if (recipe instanceof ShapedRecipe shaped && (shaped.getWidth() > width || shaped.getHeight() > height)
                || placement.ingredients().size() > width * height) {
            return failed(Status.GRID_TOO_SMALL);
        }
        List<Slot> inventory = menu.slots.stream().filter(slot -> slot.container == player.getInventory()
                        && slot.getSlotIndex() >= 0 && slot.getSlotIndex() < 36)
                .sorted(Comparator.comparingInt(Slot::getSlotIndex)).toList();
        List<Slot> grid = menu.getInputGridSlots();
        if (inventory.size() != 36 || grid.size() != width * height) {
            return failed(Status.UNSUPPORTED_MENU);
        }
        for (int slot = 0; slot < inventory.size(); slot++) {
            if (inventory.get(slot).getSlotIndex() != slot) {
                return failed(Status.UNSUPPORTED_MENU);
            }
        }
        List<Slot> slots = new ArrayList<>(inventory);
        slots.addAll(grid);
        List<ItemStack> before = slots.stream().map(slot -> slot.getItem().copy()).toList();
        CraftingInput existing = CraftingInput.of(width, height, before.subList(36, before.size()));
        if (requestedSets == 0 && crafting.matches(existing, player.level())
                && ItemStack.matches(crafting.assemble(existing), expectedOutput)) {
            // Fill-one means at least one set, not add-one. Keep valid shifted/mirrored shapes and all
            // existing counts, including full stacks, instead of reorganizing a grid that already works.
            return new Prepared(Status.READY, slots, before, before, expectedOutput.copy());
        }
        List<Optional<Predicate<ItemResource>>> targets = new ArrayList<>();
        grid.forEach(ignored -> targets.add(Optional.empty()));
        PlaceRecipeHelper.placeRecipe(width, height, recipe, placement.slotsToIngredientIndex(),
                (ingredient, index, x, y) -> {
                    if (ingredient >= 0) {
                        targets.set(index, Optional.of(resource -> placement.ingredients().get(ingredient).test(resource.toStack())));
                    }
                });
        List<Access<ItemResource>> access = inventory.stream().map(slot -> new Access<ItemResource>(
                slot.isActive() && slot.mayPickup(player), resource -> slot.isActive() && slot.mayPlace(resource.toStack())
                        ? slot.getMaxStackSize(resource.toStack()) : 0)).toList();
        var stock = inventory.stream().map(CraftingTransfer::stack).toList();
        var existingGrid = grid.stream().map(CraftingTransfer::stack).toList();
        CraftingFillPlan.Plan<ItemResource> plan = requestedSets == 64
                ? CraftingFillPlan.maximum(ItemResource.EMPTY, ItemResource::getMaxStackSize, stock, access, existingGrid, targets)
                : CraftingFillPlan.plan(ItemResource.EMPTY, ItemResource::getMaxStackSize, stock, access, existingGrid,
                        targets, 1, requestedSets == 0);
        if (plan.status() != CraftingFillPlan.Status.READY) {
            return failed(plan.status() == CraftingFillPlan.Status.MISSING_INPUTS ? Status.MISSING_INPUTS : Status.INVENTORY_FULL);
        }
        List<ItemStack> after = new ArrayList<>();
        plan.inventory().forEach(stack -> after.add(stack.resource().toStack(stack.count())));
        plan.grid().forEach(stack -> after.add(stack.resource().toStack(stack.count())));
        for (int index = 0; index < slots.size(); index++) {
            Slot slot = slots.get(index);
            ItemStack old = before.get(index);
            ItemStack next = after.get(index);
            if (!ItemStack.matches(old, next) && (!slot.isActive()
                    || !old.isEmpty() && !slot.mayPickup(player)
                    || !next.isEmpty() && (!slot.mayPlace(next) || next.getCount() > slot.getMaxStackSize(next)))) {
                return failed(Status.BLOCKED_SLOT);
            }
        }
        CraftingInput input = CraftingInput.of(width, height, after.subList(36, after.size()));
        if (!crafting.matches(input, player.level())) {
            return failed(Status.UNSUPPORTED_RECIPE);
        }
        ItemStack output = crafting.assemble(input);
        if (output.isEmpty() || !output.isItemEnabled(player.level().enabledFeatures())
                || !ItemStack.matches(output, expectedOutput)) {
            return failed(Status.OUTPUT_MISMATCH);
        }
        return new Prepared(Status.READY, slots, before, after, output);
    }

    private static Stack<ItemResource> stack(Slot slot) {
        ItemStack stack = slot.getItem();
        return new Stack<>(ItemResource.of(stack), stack.getCount());
    }
}
