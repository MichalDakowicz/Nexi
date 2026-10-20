package nexi.client.recipe;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import nexi.client.recipe.RecipeRenderer.Tile;

/** Recipe-specific context appended after native item tooltips; never substitutes for ingredient predicates. */
final class IngredientTooltips {
    private IngredientTooltips() {}

    static List<Component> append(List<Component> nativeLines, Tile tile, ItemStack shown) {
        if (tile != null) nativeLines = properties(nativeLines, tile.ingredient());
        if (tile != null && tile.processing() != null) {
            nativeLines = new ArrayList<>(nativeLines);
            nativeLines.addAll(ProcessingTooltips.lines(tile.processing()));
        }
        if (tile == null || tile.input() < 0 || !tile.stackVisible() || shown.isEmpty()) return nativeLines;
        List<Component> lines = new ArrayList<>(nativeLines);
        var ingredient = tile.ingredient();
        if (shown.getCount() > 1) {
            lines.add(Component.translatable("screen.nexi.ingredient_amount", shown.getCount()).withStyle(ChatFormatting.GRAY));
        }
        if (ingredient.display() != null) {
            Set<String> tags = new LinkedHashSet<>();
            tags(ingredient.display(), tags);
            tags.stream().limit(4).forEach(tag -> lines.add(Component.translatable("screen.nexi.ingredient_tag", "#" + tag)
                    .withStyle(ChatFormatting.GRAY)));
            if (tags.size() > 4) lines.add(Component.translatable("screen.nexi.more_tags", tags.size() - 4).withStyle(ChatFormatting.GRAY));
        }
        var alternatives = ItemStackLinkedSet.createTypeAndComponentsSet();
        alternatives.addAll(ingredient.stacks());
        if (alternatives.size() > 1) {
            lines.add(Component.translatable("screen.nexi.ingredient_alternatives", alternatives.size()).withStyle(ChatFormatting.GRAY));
        }
        var returned = ingredient.returned().stream()
                .filter(option -> ItemStack.isSameItemSameComponents(option.input(), shown))
                .flatMap(option -> option.stacks().stream()).toList();
        returned.stream().limit(4).forEach(stack -> lines.add(Component.translatable("screen.nexi.ingredient_returned",
                stack.getCount(), stack.getHoverName()).withStyle(ChatFormatting.GRAY)));
        if (returned.size() > 4) {
            lines.add(Component.translatable("screen.nexi.more_returns", returned.size() - 4).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    static List<Component> properties(List<Component> base, RecipeView.Ingredient ingredient) {
        List<Component> lines = new ArrayList<>(base);
        var facts = ingredient.properties();
        if (facts.catalyst()) lines.add(Component.translatable("screen.nexi.ingredient_catalyst"));
        if (!facts.chance().equals(nexi.core.recipe.CostFraction.ONE)) lines.add(Component.translatable(
                "screen.nexi.ingredient_chance", facts.chance().multiply(nexi.core.recipe.CostFraction.of(100, 1)).display()));
        if (facts.toolDamage() > 0) lines.add(Component.translatable("screen.nexi.ingredient_tool_damage", facts.toolDamage()));
        for (var value : facts.returned().stream().limit(12).toList()) lines.add(Component.translatable(
                "screen.nexi.ingredient_returned", value.amount().display(), nexi.client.ingredient.Ingredients.name(value)));
        return List.copyOf(lines);
    }

    private static void tags(SlotDisplay display, Set<String> tags) {
        switch (display) {
            case SlotDisplay.TagSlotDisplay tag -> tags.add(tag.tag().location().toString());
            case SlotDisplay.Composite composite -> composite.contents().forEach(child -> tags(child, tags));
            case SlotDisplay.WithRemainder remainder -> tags(remainder.input(), tags);
            case SlotDisplay.OnlyWithComponent filtered -> tags(filtered.source(), tags);
            case SlotDisplay.WithAnyPotion potions -> tags(potions.display(), tags);
            default -> { }
        }
    }
}
