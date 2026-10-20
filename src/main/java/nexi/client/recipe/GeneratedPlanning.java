package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.FireworkRocketRecipe;
import net.minecraft.world.item.crafting.FireworkStarFadeRecipe;
import net.minecraft.world.item.crafting.FireworkStarRecipe;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.BrewingPlan;
import nexi.core.recipe.CostFraction;
import nexi.core.recipe.MaterialPlan;
import nexi.core.recipe.MaterialPlan.Choice;
import nexi.core.recipe.MaterialPlan.Part;
import nexi.core.recipe.ProcessingFacts.NativePlan;
import nexi.core.recipe.RecipeEffects;

/** Revalidates exact generated routes for read-only trees, separately from physical transfer support. */
final class GeneratedPlanning {
    private GeneratedPlanning() {}
    static Choice<ItemResource> resolve(RecipeView view, ItemStack expected) {
        if (!(view.processing() instanceof NativePlan plan) || Minecraft.getInstance().level == null) return unsupported();
        var inputs = new ArrayList<ItemStack>();
        for (var ingredient : view.inputs()) {
            if (ingredient.stacks().size() > 1) return unsupported();
            inputs.add(ingredient.empty() ? ItemStack.EMPTY : ingredient.at(0).copyWithCount(1));
        }
        switch (plan.process()) {
            case BREWING -> {
                if (inputs.size() != 2 || inputs.stream().anyMatch(ItemStack::isEmpty)) return unsupported();
                var brewing = Minecraft.getInstance().level.potionBrewing();
                if (!brewing.hasMix(inputs.get(0).copy(), inputs.get(1).copy())) return unsupported();
                var output = brewing.mix(inputs.get(1).copy(), inputs.get(0).copy());
                var repeated = brewing.mix(inputs.get(1).copy(), inputs.get(0).copy());
                if (output.getCount() != 1 || expected.getCount() != 3
                        || !ItemStack.matches(output.copyWithCount(1), expected.copyWithCount(1)) || !ItemStack.matches(output, repeated)) return unsupported();
                return Choice.recipe(BrewingPlan.batch(view.id(), ItemResource.of(inputs.get(0)), ItemResource.of(inputs.get(1)), ItemResource.of(output)));
            }
            case WATER_FILLING -> {
                if (inputs.size() != 2 || !inputs.getFirst().is(Items.GLASS_BOTTLE)
                        || !view.inputs().get(1).properties().catalyst()
                        || view.inputs().get(1).alternatives().stream().noneMatch(value ->
                                nexi.client.ingredient.Ingredients.asFluid(value).getFluid() == net.minecraft.world.level.material.Fluids.WATER)
                        || !ItemStack.matches(expected, PotionContents.createItemStack(Items.POTION, Potions.WATER))) return unsupported();
                // World source water is an environmental prerequisite, not a consumed bucket or fuel.
                return Choice.recipe(new MaterialPlan.Formula<>(view.id(), ItemResource.of(expected), 1,
                        List.of(new Part<>(ItemResource.of(inputs.getFirst()), 1))));
            }
            case FIREWORK_CRAFTING -> {
                var holder = RecipeCatalog.nativeRecipe(plan.recipeId());
                if (holder == null || !(holder.value() instanceof FireworkStarRecipe || holder.value() instanceof FireworkStarFadeRecipe
                        || holder.value() instanceof FireworkRocketRecipe) || inputs.size() != view.grid().columns() * view.grid().rows()) return unsupported();
                var recipe = (CraftingRecipe) holder.value();
                var input = CraftingInput.of(view.grid().columns(), view.grid().rows(), inputs);
                if (!recipe.matches(input, Minecraft.getInstance().level)) return unsupported();
                var output = recipe.assemble(input);
                if (!ItemStack.matches(output, expected) || !ItemStack.matches(output, recipe.assemble(input))) return unsupported();
                var returned = recipe.getRemainingItems(input); var repeated = recipe.getRemainingItems(input);
                if (returned.size() != inputs.size() || repeated.size() != inputs.size()) return unsupported();
                for (int i = 0; i < returned.size(); i++) if (!ItemStack.matches(returned.get(i), repeated.get(i))) return unsupported();
                var parts = inputs.stream().filter(stack -> !stack.isEmpty()).map(stack -> new Part<>(ItemResource.of(stack), 1)).toList();
                var remainders = returned.stream().filter(stack -> !stack.isEmpty()).map(stack -> new Part<>(ItemResource.of(stack), stack.getCount())).toList();
                return Choice.recipe(new MaterialPlan.Formula<>(view.id(), ItemResource.of(output), output.getCount(), parts,
                        new RecipeEffects<>(remainders, List.of(), List.of(), Map.of(), CostFraction.ONE)));
            }
        }
        return unsupported();
    }
    private static Choice<ItemResource> unsupported() { return Choice.blocked(MaterialPlan.Reason.UNSUPPORTED); }
}
