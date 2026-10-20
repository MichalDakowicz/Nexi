package nexi.recipe;

import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.recipe.CraftingTransfer.Status;

/** Input-only native furnace plans. Fuel, output taking, burning, remainders and XP remain user/native-owned. */
final class FurnaceTransfer {
    private FurnaceTransfer() {}

    static WorkstationTransfers.Plan prepare(Player player, AbstractContainerMenu rawMenu, List<Slot> sources,
            List<Supply<ItemResource>> network, Recipe<?> rawRecipe, ItemStack expected, int requestedSets) {
        RecipeType<?> type = rawMenu.getClass() == FurnaceMenu.class ? RecipeType.SMELTING
                : rawMenu.getClass() == BlastFurnaceMenu.class ? RecipeType.BLASTING
                : rawMenu.getClass() == SmokerMenu.class ? RecipeType.SMOKING : null;
        if (type == null) return WorkstationTransfers.failed(Status.UNSUPPORTED_MENU);
        if (rawRecipe.getType() != type || rawRecipe.getClass() != SmeltingRecipe.class
                && rawRecipe.getClass() != BlastingRecipe.class && rawRecipe.getClass() != SmokingRecipe.class) {
            return WorkstationTransfers.failed(Status.WRONG_WORKSTATION);
        }
        if (!player.containerMenu.getCarried().isEmpty() || !rawMenu.getCarried().isEmpty()) {
            return WorkstationTransfers.failed(Status.CURSOR_OCCUPIED);
        }
        var menu = (AbstractFurnaceMenu) rawMenu;
        var recipe = (AbstractCookingRecipe) rawRecipe;
        if (recipe.cookingTime() < 1) return WorkstationTransfers.failed(Status.UNSUPPORTED_RECIPE);
        Slot input = menu.getSlot(AbstractFurnaceMenu.INGREDIENT_SLOT);
        // Fuel must not be passed even as an extraction source. The earlier planner silently burned
        // valuable burnable items; filling has no authority over the fuel slot in either direction.
        var excluded = List.of(input, menu.getSlot(AbstractFurnaceMenu.FUEL_SLOT), menu.getResultSlot());
        var targets = List.of(Optional.<Predicate<ItemResource>>of(resource -> recipe.input().test(resource.toStack())));
        var plan = WorkstationInputs.prepare(player, sources, network, List.of(input), excluded, targets, requestedSets);
        if (plan.prepared().status() != Status.READY) {
            return plan.prepared().status() == Status.MISSING_INPUTS
                    ? WorkstationTransfers.failed(Status.MISSING_COOKING_INPUTS) : plan;
        }
        var recipeInput = new SingleRecipeInput(plan.prepared().after().getLast());
        ItemStack output = recipe.assemble(recipeInput);
        if (!recipe.matches(recipeInput, player.level()) || !ItemStack.matches(output, expected)
                || output.isEmpty() || !output.isItemEnabled(player.level().enabledFeatures())) {
            return WorkstationTransfers.failed(Status.OUTPUT_MISMATCH);
        }
        ItemStack heldResult = menu.getResultSlot().getItem();
        if (!heldResult.isEmpty() && (!ItemStack.isSameItemSameComponents(heldResult, output)
                || (long) heldResult.getCount() + output.getCount() > menu.getResultSlot().getMaxStackSize(output))) {
            return WorkstationTransfers.failed(Status.OUTPUT_BLOCKED);
        }
        return WorkstationTransfers.output(plan, output);
    }
}
