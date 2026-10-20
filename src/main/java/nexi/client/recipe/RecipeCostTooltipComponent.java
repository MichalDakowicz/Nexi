package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.CostFraction;
import nexi.core.recipe.MaterialPlan;

/** Compact EMI-style recursive cost preview; fractions describe normalized costs, not partial items. */
final class RecipeCostTooltipComponent implements ClientTooltipComponent {
    private record Row(ItemResource resource, long count, boolean returned) {}
    private final List<Row> rows = new ArrayList<>();
    private final long divisor;
    private final boolean partial;
    private final boolean estimated;
    private final int omitted;
    private final int width;

    RecipeCostTooltipComponent(MaterialPlan.Plan<ItemResource> plan, long divisor) {
        this.divisor = Math.max(1, divisor);
        this.partial = !plan.complete();
        this.estimated = plan.estimated();
        var screen = net.minecraft.client.Minecraft.getInstance().gui.screen();
        this.width = screen == null ? 192 : Math.max(40, Math.min(192, screen.width - 24));
        int maximumRows = screen == null ? 4 : Math.clamp((screen.height - 140) / 18, 1, 4);
        plan.materials().forEach(part -> this.rows.add(new Row(part.resource(), part.count(), false)));
        plan.returned().forEach(part -> this.rows.add(new Row(part.resource(), part.count(), true)));
        this.omitted = Math.max(0, this.rows.size() - maximumRows);
        if (this.rows.size() > maximumRows) this.rows.subList(maximumRows, this.rows.size()).clear();
    }

    @Override public int getWidth(Font font) { return this.width; }
    @Override public int getHeight(Font font) { return 12 + this.rows.size() * 18 + (this.partial || this.omitted > 0 || this.estimated ? 12 : 0); }

    @Override public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        graphics.text(font, font.plainSubstrByWidth(Component.translatable("screen.nexi.tree.cost_per_item").getString(), this.width), x, y + 2, 0xFFBBBBBB, false);
        for (int index = 0; index < this.rows.size(); index++) {
            var row = this.rows.get(index);
            String amount = CostFraction.of(row.count(), this.divisor).display();
            String text = (this.estimated ? "≈" : "") + (row.returned() ? "+ " : "") + amount + " × "
                    + row.resource().toStack().getHoverName().getString();
            graphics.text(font, font.plainSubstrByWidth(text, this.width - 20), x + 20, y + 16 + index * 18,
                    row.returned() ? 0xFF88FF88 : 0xFFFFFFFF, false);
        }
        if (this.partial || this.omitted > 0 || this.estimated) graphics.text(font, font.plainSubstrByWidth(Component.translatable(
                this.partial ? "screen.nexi.tree.partial" : this.estimated ? "screen.nexi.tree.chance_cost" : "screen.nexi.tree.more_costs", this.omitted).getString(), this.width),
                x, y + 13 + this.rows.size() * 18, this.partial ? 0xFFFF7777 : 0xFFFFCC55, false);
    }

    @Override public void extractImage(Font font, int x, int y, int width, int height, GuiGraphicsExtractor graphics) {
        for (int index = 0; index < this.rows.size(); index++) graphics.item(this.rows.get(index).resource().toStack(), x, y + 12 + index * 18);
    }
}
