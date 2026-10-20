package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.client.compat.WorkspaceScreens;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.MissingIngredients;
import nexi.core.recipe.MissingIngredients.Requirement;

/** Read-only, one-recipe material availability. Never confuses result/cursor stacks with input stock. */
final class RecipeAvailability {
    private RecipeAvailability() {}

    static Set<Integer> missing(RecipeView recipe) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null) {
            return Set.of();
        }
        try {
            List<Supply<ItemResource>> stock = stock(recipe);
            List<Requirement<ItemResource>> requirements = new ArrayList<>();
            var holder = RecipeCatalog.transferRecipe(recipe.id());
            var placement = holder == null ? null : holder.value().placementInfo();
            for (int index = 0; index < recipe.inputs().size(); index++) {
                var display = recipe.inputs().get(index);
                Predicate<ItemResource> accepts = resource -> display.accepts().test(resource.toStack());
                if (placement != null && index < placement.slotsToIngredientIndex().size()) {
                    int nativeIndex = placement.slotsToIngredientIndex().getInt(index);
                    if (nativeIndex < 0) {
                        continue;
                    }
                    var nativeIngredient = placement.ingredients().get(nativeIndex);
                    accepts = resource -> nativeIngredient.test(resource.toStack());
                } else if (display.stacks().isEmpty()) {
                    continue;
                }
                requirements.add(new Requirement<>(index, accepts, 1));
            }
            return MissingIngredients.find(stock, requirements);
        } catch (RuntimeException exception) {
            // A broken custom ingredient should not break recipe rendering or pretend everything is
            // missing. Transfer still performs its own guarded native validation when clicked.
            return Set.of();
        }
    }

    static List<Supply<ItemResource>> stock(RecipeView recipe) {
        var client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return List.of();
        var screen = client.gui.screen();
        var workspace = screen == null ? null : WorkspaceScreens.stock(screen, recipe);
        if (workspace != null) {
            return workspace;
        }
        List<Supply<ItemResource>> stock = new ArrayList<>();
        if (screen instanceof AbstractContainerScreen<?> container && container.getMenu() == client.player.containerMenu) {
            var menu = container.getMenu();
            var slots = new ArrayList<Slot>();
            menu.slots.stream().filter(slot -> slot.container == client.player.getInventory()
                    && slot.getSlotIndex() >= 0 && slot.getSlotIndex() < 36).forEach(slots::add);
            if (menu instanceof AbstractCraftingMenu crafting) {
                slots.addAll(crafting.getInputGridSlots());
            } else if (menu instanceof AbstractFurnaceMenu) {
                slots.add(menu.getSlot(0));
            } else if (menu instanceof StonecutterMenu) {
                slots.add(menu.getSlot(0));
            } else if (menu instanceof SmithingMenu) {
                slots.addAll(menu.slots.subList(0, 3));
            }
            var seen = new java.util.IdentityHashMap<net.minecraft.world.Container, Set<Integer>>();
            for (Slot slot : slots) {
                if (slot.isActive() && slot.mayPickup(client.player) && !slot.getItem().isEmpty()
                        && seen.computeIfAbsent(slot.container, ignored -> new java.util.HashSet<>()).add(slot.getSlotIndex())) {
                    stock.add(new Supply<>(ItemResource.of(slot.getItem()), slot.getItem().getCount()));
                }
            }
        } else {
            client.player.getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty())
                    .forEach(stack -> stock.add(new Supply<>(ItemResource.of(stack), stack.getCount())));
        }
        return stock;
    }
}
