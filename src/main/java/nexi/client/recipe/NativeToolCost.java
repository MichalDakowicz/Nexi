package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.RecipeEffects;
import org.jspecify.annotations.Nullable;

/** Proves linear native wear over the complete remaining tool life; display text is never evidence. */
final class NativeToolCost {
    private NativeToolCost() {}

    static RecipeEffects.@Nullable Tool<ItemResource> inspect(CraftingRecipe recipe, CraftingInput input,
            int slot, ItemStack output, ItemStack remainder) {
        ItemStack original = input.getItem(slot);
        if (!original.isDamageableItem() || !remainder.is(original.getItem()) || remainder.getCount() != 1) return null;
        int wear = remainder.getDamageValue() - original.getDamageValue();
        int durability = original.getMaxDamage() - original.getDamageValue();
        if (wear <= 0 || wear > durability) return null;
        var normalized = remainder.copy();
        normalized.setDamageValue(original.getDamageValue());
        if (!ItemStack.isSameItemSameComponents(original, normalized)) return null;
        int uses = 1 + (durability - 1) / wear;
        if (uses > 1024) return null;
        for (int step = 0; step < uses; step++) {
            var tool = original.copyWithCount(1);
            tool.setDamageValue(original.getDamageValue() + step * wear);
            var stacks = new ArrayList<ItemStack>();
            for (int index = 0; index < input.size(); index++) stacks.add(index == slot ? tool : input.getItem(index).copy());
            var probe = CraftingInput.of(input.width(), input.height(), stacks);
            if (!recipe.matches(probe, Minecraft.getInstance().level) || !ItemStack.matches(output, recipe.assemble(probe))) return null;
            var returned = recipe.getRemainingItems(probe);
            var again = recipe.getRemainingItems(probe);
            if (returned.size() != input.size() || again.size() != input.size()) return null;
            for (int index = 0; index < returned.size(); index++) if (!ItemStack.matches(returned.get(index), again.get(index))) return null;
            var next = returned.get(slot);
            if (step == uses - 1) {
                if (!next.isEmpty()) return null;
            } else {
                var expected = tool.copy();
                expected.setDamageValue(tool.getDamageValue() + wear);
                if (!ItemStack.matches(expected, next)) return null;
            }
        }
        return new RecipeEffects.Tool<>(ItemResource.of(original), 1, wear, durability);
    }
}
