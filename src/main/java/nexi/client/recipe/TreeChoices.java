package nexi.client.recipe;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.grid.SidebarLayout.Bounds;
import org.jspecify.annotations.Nullable;

/** Scrollable route and per-slot variant selection inside the live tree, not another game screen. */
final class TreeChoices {
    private record Row(ItemStack stack, Component label, @Nullable String recipe, int slot, boolean selected) {}
    private final RecipeTreeModel model;
    private final ItemResource resource;
    private final List<Row> rows = new ArrayList<>();
    private int offset;

    TreeChoices(RecipeTreeModel model, ItemResource resource) {
        this.model = model;
        this.resource = resource;
        this.rebuild();
    }

    private void rebuild() {
        this.rows.clear();
        this.rows.add(new Row(this.resource.toStack(), Component.translatable("screen.nexi.tree.choose_raw"), null, -2, false));
        for (var option : this.model.recipeOptions(this.resource)) {
            this.rows.add(new Row(option.output(), Component.translatable(option.kind().translationKey()).append(" · ")
                    .append(option.id()), option.id(), -1, option.selected()));
        }
        for (var input : this.model.inputOptions(this.resource)) {
            this.rows.add(new Row(ItemStack.EMPTY, Component.translatable("screen.nexi.tree.choose_slot", input.slot() + 1), null, -3, false));
            for (var variant : input.alternatives()) this.rows.add(new Row(variant.toStack(), variant.toStack().getHoverName(), null,
                    input.slot(), variant.equals(input.selected())));
        }
    }

    void refresh() { this.rebuild(); }

    private Bounds list(Bounds bounds) { return new Bounds(bounds.x(), bounds.y() + 18, bounds.width(), Math.max(1, bounds.height() - 18)); }
    private void clamp(Bounds bounds) { this.offset = Math.clamp(this.offset, 0, Math.max(0, this.rows.size() * 22 - this.list(bounds).height())); }

    private @Nullable Row rowAt(Bounds bounds, double x, double y) {
        var list = this.list(bounds);
        if (!list.contains(x, y)) return null;
        int index = (int) (y - list.y() + this.offset) / 22;
        return index < this.rows.size() ? this.rows.get(index) : null;
    }

    boolean click(Bounds bounds, MouseButtonEvent mouse) {
        this.clamp(bounds);
        if (!bounds.contains(mouse.x(), mouse.y())) return false;
        if (mouse.button() != 0) return true;
        var row = this.rowAt(bounds, mouse.x(), mouse.y());
        if (row == null) return true;
        if (row.slot() == -2) this.model.select(this.resource, null);
        else if (row.slot() == -1) this.model.select(this.resource, row.recipe());
        else if (row.slot() >= 0) this.model.selectIngredient(this.resource, row.slot(), ItemResource.of(row.stack()));
        this.rebuild();
        this.clamp(bounds);
        return true;
    }

    void scroll(Bounds bounds, double steps) { this.offset -= (int) Math.signum(steps) * 44; this.clamp(bounds); }
    boolean done(Bounds bounds, double x, double y) { return new Bounds(bounds.x() + bounds.width() - 50, bounds.y(), 50, 16).contains(x, y); }
    ItemStack itemAt(Bounds bounds, double x, double y) {
        var row = this.rowAt(bounds, x, y);
        return row == null ? ItemStack.EMPTY : row.stack();
    }
    @Nullable RecipeView recipeAt(Bounds bounds, double x, double y) {
        var row = this.rowAt(bounds, x, y);
        return row == null || row.recipe() == null ? null : RecipeCatalog.bookmark(row.recipe(), row.stack());
    }

    void render(GuiGraphicsExtractor graphics, Bounds bounds, int mouseX, int mouseY) {
        this.clamp(bounds);
        var font = Minecraft.getInstance().font;
        graphics.text(font, Component.translatable("screen.nexi.tree.choices"), bounds.x() + 3, bounds.y() + 3, -1, false);
        graphics.text(font, Component.translatable("gui.done"), bounds.x() + bounds.width() - 45, bounds.y() + 3,
                this.done(bounds, mouseX, mouseY) ? 0xFF22FFFF : -1, false);
        var list = this.list(bounds);
        graphics.enableScissor(list.x(), list.y(), list.x() + list.width(), list.y() + list.height());
        try {
            for (int index = 0; index < this.rows.size(); index++) {
                int y = list.y() + index * 22 - this.offset;
                if (y + 22 <= list.y() || y >= list.y() + list.height()) continue;
                var row = this.rows.get(index);
                if (row.selected()) graphics.fill(list.x(), y, list.x() + list.width(), y + 21, 0x5055CC88);
                if (new Bounds(list.x(), y, list.width(), 22).contains(mouseX, mouseY)) {
                    graphics.fill(list.x(), y, list.x() + list.width(), y + 21, 0x40FFFFFF);
                }
                if (!row.stack().isEmpty()) graphics.item(row.stack(), list.x() + 3, y + 2);
                graphics.text(font, font.plainSubstrByWidth(row.label().getString(), Math.max(1, list.width() - 26)),
                        list.x() + 24, y + 6, row.slot() == -3 ? 0xFFFFCC55 : -1, false);
            }
        } finally { graphics.disableScissor(); }
    }
}
