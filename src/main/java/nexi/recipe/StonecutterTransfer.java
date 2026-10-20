package nexi.recipe;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.core.recipe.RecipeSelection;
import nexi.recipe.CraftingTransfer.Status;

/** Selects the recipe through native stonecutter controls; its result remains an untaken native preview. */
final class StonecutterTransfer {
    private StonecutterTransfer() {}

    static WorkstationTransfers.Plan prepare(Player player, StonecutterMenu menu, List<Slot> sources,
            List<Supply<ItemResource>> network, Recipe<?> rawRecipe, ItemStack expected, int sets) {
        // VStorage's client delegate captures native button ids in an anonymous subclass. Server-side
        // menus still require the exact vanilla class, so custom side effects need their own handler.
        if (!player.level().isClientSide() && menu.getClass() != StonecutterMenu.class) {
            return WorkstationTransfers.failed(Status.UNSUPPORTED_MENU);
        }
        if (rawRecipe.getClass() != StonecutterRecipe.class) return WorkstationTransfers.failed(Status.WRONG_WORKSTATION);
        if (!player.containerMenu.getCarried().isEmpty() || !menu.getCarried().isEmpty()) {
            return WorkstationTransfers.failed(Status.CURSOR_OCCUPIED);
        }
        var recipe = (StonecutterRecipe) rawRecipe;
        var input = menu.getSlot(StonecutterMenu.INPUT_SLOT);
        var targets = List.of(Optional.<Predicate<ItemResource>>of(resource -> recipe.input().test(resource.toStack())));
        var plan = WorkstationInputs.prepare(player, sources, network, List.of(input),
                List.of(input, menu.getSlot(StonecutterMenu.RESULT_SLOT)), targets, sets);
        if (plan.prepared().status() != Status.READY) return plan;
        var recipeInput = new SingleRecipeInput(plan.prepared().after().getLast());
        ItemStack output = recipe.assemble(recipeInput);
        if (!recipe.matches(recipeInput, player.level()) || !ItemStack.matches(output, expected)
                || output.isEmpty() || !output.isItemEnabled(player.level().enabledFeatures())) {
            return WorkstationTransfers.failed(Status.OUTPUT_MISMATCH);
        }
        return WorkstationTransfers.output(plan, output);
    }

    static int selection(Player player, StonecutterMenu menu, RecipeHolder<?> holder, ItemStack input) {
        // Native slotsChanged refreshes the list on item-type changes only. If components change on the
        // same item, validate its existing visible list too; never guess a client or stale button index.
        var recipes = input.is(menu.getSlot(StonecutterMenu.INPUT_SLOT).getItem().getItem())
                ? menu.getVisibleRecipes() : player.level().recipeAccess().stonecutterRecipes().selectByInput(input);
        return RecipeSelection.find(recipes.entries(), holder.id(), entry -> entry.recipe().recipe().map(RecipeHolder::id),
                entry -> entry.input().test(input));
    }

    static void select(Player player, StonecutterMenu menu, RecipeHolder<?> holder, ItemStack expected) {
        int index = selection(player, menu, holder, menu.getSlot(StonecutterMenu.INPUT_SLOT).getItem());
        if (index < 0) throw new IllegalStateException("Validated stonecutter recipe disappeared before selection");
        menu.clickMenuButton(player, index);
        if (!ItemStack.matches(menu.getSlot(StonecutterMenu.RESULT_SLOT).getItem(), expected)) {
            throw new IllegalStateException("Native stonecutter result differs from validated recipe");
        }
    }

    static void restoreSelection(Player player, StonecutterMenu menu, int selected) {
        // Invalid native button ids do not reset selection. Briefly empty the restored menu-owned input
        // to run vanilla's own reset, then restore its stack and previous selection without taking output.
        var slot = menu.getSlot(StonecutterMenu.INPUT_SLOT);
        ItemStack input = slot.getItem().copy();
        slot.set(ItemStack.EMPTY);
        slot.set(input);
        if (selected >= 0) menu.clickMenuButton(player, selected);
    }
}
