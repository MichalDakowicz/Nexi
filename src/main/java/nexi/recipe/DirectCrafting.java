package nexi.recipe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.CraftingFillPlan.Access;
import nexi.core.recipe.CraftingFillPlan.Stack;
import nexi.core.recipe.CraftingTakePlan;
import nexi.core.recipe.CraftingTakePlan.Destination;
import nexi.recipe.CraftingTransfer.Prepared;
import nexi.recipe.CraftingTransfer.Status;

/** Shared first-step preview and server preflight. Result consumption always belongs to the native menu. */
public final class DirectCrafting {
    public static final int MAX_CRAFTS = 64;

    private DirectCrafting() {}

    public record Checked(Status status, Prepared fill) {}

    public static String messageKey(Status status) {
        return switch (status) {
            case READY -> "transfer.nexi.craft_ready";
            case UNSUPPORTED_MENU -> "transfer.nexi.craft_unsupported_menu";
            case UNSUPPORTED_RECIPE -> "transfer.nexi.craft_unsupported_recipe";
            case UNAVAILABLE_CAPABILITY -> "transfer.nexi.craft_unavailable_capability";
            case CURSOR_OCCUPIED -> "transfer.nexi.craft_cursor_occupied";
            default -> status.translationKey();
        };
    }

    public static Checked prepare(Player player, Recipe<?> recipe, ItemStack expectedOutput, Destination destination) {
        if (expectedOutput.isEmpty() || expectedOutput.isDamaged() && expectedOutput.getMaxStackSize() != 1
                || !expectedOutput.isItemEnabled(player.level().enabledFeatures())) {
            return new Checked(Status.UNSUPPORTED_RECIPE, CraftingTransfer.failed(Status.UNSUPPORTED_RECIPE));
        }
        if (destination == Destination.INVENTORY && !player.containerMenu.getCarried().isEmpty()) {
            return new Checked(Status.CURSOR_OCCUPIED, CraftingTransfer.failed(Status.CURSOR_OCCUPIED));
        }
        Prepared fill = CraftingTransfer.prepareForCraft(player, recipe, expectedOutput);
        if (fill.status() != Status.READY) return new Checked(fill.status(), fill);
        var menu = (AbstractCraftingMenu) player.containerMenu;
        if (!menu.getResultSlot().isActive() || !menu.getResultSlot().mayPickup(player)
                || menu.getInputGridSlots().stream().anyMatch(slot -> !slot.isActive() || !slot.mayPickup(player))) {
            return new Checked(Status.BLOCKED_SLOT, fill);
        }
        var grid = fill.after().subList(36, fill.after().size());
        var positioned = CraftingInput.ofPositioned(menu.getGridWidth(), menu.getGridHeight(), grid);
        var nativeReturns = ((CraftingRecipe) recipe).getRemainingItems(positioned.input());
        if (nativeReturns.size() != positioned.input().size()) return new Checked(Status.UNSUPPORTED_RECIPE, fill);
        List<ItemStack> returns = new ArrayList<>(Collections.nCopies(grid.size(), ItemStack.EMPTY));
        for (int y = 0; y < positioned.input().height(); y++) {
            for (int x = 0; x < positioned.input().width(); x++) {
                ItemStack remainder = nativeReturns.get(x + y * positioned.input().width());
                // Native damaged tools are non-stackable: our exact-resource, capacity-one path has the
                // same empty-slot behavior as Inventory.add. Refuse exotic stackable damaged returns.
                if (remainder.isDamaged() && (remainder.getMaxStackSize() != 1 || remainder.getCount() != 1)) {
                    return new Checked(Status.UNSUPPORTED_RECIPE, fill);
                }
                returns.set(x + positioned.left() + (y + positioned.top()) * menu.getGridWidth(), remainder.copy());
            }
        }
        // quickMoveStack traverses the native menu backwards (hotbar first), not sorted inventory order.
        List<Integer> outputOrder = new ArrayList<>();
        for (int index = menu.slots.size() - 1; index >= 0; index--) {
            var slot = menu.slots.get(index);
            if (slot.container == player.getInventory() && slot.getSlotIndex() >= 0 && slot.getSlotIndex() < 36) {
                outputOrder.add(slot.getSlotIndex());
            }
        }
        List<Integer> returnOrder = new ArrayList<>();
        returnOrder.add(player.getInventory().getSelectedSlot());
        for (int index = 0; index < 36; index++) if (!returnOrder.contains(index)) returnOrder.add(index);
        List<Access<ItemResource>> access = fill.slots().subList(0, 36).stream().map(slot -> new Access<ItemResource>(false,
                resource -> slot.isActive() && slot.mayPlace(resource.toStack())
                        ? slot.getMaxStackSize(resource.toStack()) : 0)).toList();
        var plan = CraftingTakePlan.plan(ItemResource.EMPTY, ItemResource::getMaxStackSize,
                fill.after().subList(0, 36).stream().map(DirectCrafting::stack).toList(), access, outputOrder, returnOrder,
                grid.stream().map(DirectCrafting::stack).toList(), returns.stream().map(DirectCrafting::stack).toList(),
                stack(menu.getCarried()), stack(expectedOutput), destination);
        Status status = switch (plan.status()) {
            case READY -> Status.READY;
            case OUTPUT_FULL -> Status.CRAFT_OUTPUT_FULL;
            case REMAINDER_FULL -> Status.CRAFT_REMAINDER_FULL;
            case INVALID -> Status.UNSUPPORTED_RECIPE;
        };
        return new Checked(status, fill);
    }

    private static Stack<ItemResource> stack(ItemStack stack) {
        return new Stack<>(ItemResource.of(stack), stack.getCount());
    }
}
