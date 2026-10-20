package nexi.client.recipe;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.world.item.ItemStack;

/** EMI's RecipeTooltipComponent adapted to 26.2 tooltip extraction. */
public final class RecipeTooltipComponent implements ClientTooltipComponent {
    private final RecipeView recipe;
    private final ItemStack output;

    public RecipeTooltipComponent(RecipeView recipe) {
        this(recipe, ItemStack.EMPTY);
    }

    public RecipeTooltipComponent(RecipeView recipe, ItemStack output) {
        this.recipe = recipe;
        this.output = recipe.result().stacks().stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, output))
                .findFirst().map(ItemStack::copy).orElse(ItemStack.EMPTY);
    }

    @Override
    public int getWidth(Font font) {
        return RecipeRenderer.width(this.recipe) + 8;
    }

    @Override
    public int getHeight(Font font) {
        return RecipeRenderer.height(this.recipe) + 10;
    }

    @Override
    public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        RecipeRenderer.preview(graphics, this.recipe, x, y, this.output);
    }
}
