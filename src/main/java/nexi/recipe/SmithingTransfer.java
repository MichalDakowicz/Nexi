package nexi.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.recipe.CraftingTransfer.Prepared;
import nexi.recipe.CraftingTransfer.Status;

/** Native upgrade/trim inputs only. Exact assembled output filters inherited base components before allocation. */
final class SmithingTransfer {
    private SmithingTransfer() {}

    static WorkstationTransfers.Plan prepare(Player player, SmithingMenu menu, List<Slot> sources,
            List<Supply<ItemResource>> network, Recipe<?> rawRecipe, ItemStack expected, int sets) {
        if (menu.getClass() != SmithingMenu.class) return WorkstationTransfers.failed(Status.UNSUPPORTED_MENU);
        if (rawRecipe.getClass() != SmithingTransformRecipe.class && rawRecipe.getClass() != SmithingTrimRecipe.class) {
            return WorkstationTransfers.failed(Status.WRONG_WORKSTATION);
        }
        if (!player.containerMenu.getCarried().isEmpty() || !menu.getCarried().isEmpty()) {
            return WorkstationTransfers.failed(Status.CURSOR_OCCUPIED);
        }
        var recipe = (SmithingRecipe) rawRecipe;
        Predicate<ItemResource> base = resource -> recipe.baseIngredient().test(resource.toStack());
        Optional<Predicate<ItemResource>> addition = predicate(recipe.additionIngredient());
        ItemStack probeAddition = ItemStack.EMPTY;
        if (recipe instanceof SmithingTrimRecipe) {
            var wantedTrim = expected.get(DataComponents.TRIM);
            if (wantedTrim == null) return WorkstationTransfers.failed(Status.OUTPUT_MISMATCH);
            Predicate<ItemResource> material = resource -> recipe.additionIngredient().orElseThrow().test(resource.toStack())
                    && java.util.Objects.equals(resource.toStack().get(DataComponents.PROVIDES_TRIM_MATERIAL), wantedTrim.material());
            addition = Optional.of(material);
            // Exact native trim recipes derive output from base + material; template components do not
            // affect assembly. Use an actual eligible material example, never synthesize a physical item.
            var candidates = new ArrayList<ItemStack>();
            candidates.add(menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).getItem());
            sources.stream().filter(slot -> slot.isActive() && slot.mayPickup(player)).map(Slot::getItem).forEach(candidates::add);
            network.stream().filter(stock -> stock.count() > 0).map(stock -> stock.resource().toStack()).forEach(candidates::add);
            probeAddition = candidates.stream().filter(stack -> !stack.isEmpty() && material.test(ItemResource.of(stack)))
                    .findFirst().orElse(ItemStack.EMPTY);
            if (probeAddition.isEmpty()) return WorkstationTransfers.failed(Status.MISSING_INPUTS);
        }
        ItemStack materialExample = probeAddition;
        Predicate<ItemResource> exactBase = base.and(resource -> ItemStack.matches(expected,
                recipe.assemble(new SmithingRecipeInput(ItemStack.EMPTY, resource.toStack(), materialExample))));
        var targets = List.of(predicate(recipe.templateIngredient()), Optional.of(exactBase), addition);
        var inputs = menu.slots.subList(0, 3);
        var plan = WorkstationInputs.prepare(player, sources, network, inputs, menu.slots.subList(0, 4), targets, sets);
        if (plan.prepared().status() != Status.READY) return plan;
        var input = input(plan.prepared());
        ItemStack output = recipe.assemble(input);
        if (!recipe.matches(input, player.level()) || !ItemStack.matches(output, expected)
                || output.isEmpty() || !output.isItemEnabled(player.level().enabledFeatures())) {
            return WorkstationTransfers.failed(Status.OUTPUT_MISMATCH);
        }
        return WorkstationTransfers.output(plan, output);
    }

    private static Optional<Predicate<ItemResource>> predicate(Optional<net.minecraft.world.item.crafting.Ingredient> input) {
        return input.map(ingredient -> resource -> ingredient.test(resource.toStack()));
    }

    static SmithingRecipeInput input(Prepared plan) {
        var grid = plan.after().subList(plan.after().size() - 3, plan.after().size());
        return new SmithingRecipeInput(grid.get(0), grid.get(1), grid.get(2));
    }

    static boolean matches(Player player, RecipeHolder<?> holder, Prepared plan) {
        var actual = player.level().getServer().getRecipeManager().getRecipeFor(RecipeType.SMITHING, input(plan), player.level()).orElse(null);
        return actual != null && actual.id().equals(holder.id());
    }

    static void finish(SmithingMenu menu, Prepared plan) {
        menu.createResult();
        if (!ItemStack.matches(menu.getSlot(SmithingMenu.RESULT_SLOT).getItem(), plan.output())) {
            throw new IllegalStateException("Native smithing result differs from validated recipe");
        }
    }
}
