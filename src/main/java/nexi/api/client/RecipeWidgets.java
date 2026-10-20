package nexi.api.client;

import java.util.List;
import java.util.function.LongFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import nexi.client.ingredient.Ingredients;
import nexi.client.recipe.RecipeView;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.recipe.CostFraction;

/** Local recipe coordinates; the same layout is used by pages, saved previews and hit testing. */
public final class RecipeWidgets {
    private RecipeWidgets() {}
    public record Layout(int width, int height, List<Widget> widgets) {
        public Layout {
            if (width < 1 || width > 512 || height < 1 || height > 768) throw new IllegalArgumentException("Recipe layout size");
            widgets = List.copyOf(widgets);
            if (widgets.size() > 512) throw new IllegalArgumentException("Too many recipe widgets");
            for (var widget : widgets) {
                var bounds = widget.bounds();
                if (bounds.x() < 0 || bounds.y() < 0 || bounds.width() < 1 || bounds.height() < 1
                        || (long) bounds.x() + bounds.width() > width || (long) bounds.y() + bounds.height() > height) {
                    throw new IllegalArgumentException("Recipe widget outside layout");
                }
            }
        }
    }
    public interface Widget {
        Bounds bounds();
        default void render(GuiGraphicsExtractor graphics, int x, int y, long cycle) {}
        default List<Component> tooltip() { return List.of(); }
        default boolean click(int button) { return false; }
        default RecipeView.Ingredient ingredient(long cycle) { return RecipeView.Ingredient.EMPTY; }
        default boolean output() { return false; }
        default int input() { return -1; }
    }
    public record Slot(Bounds bounds, RecipeView.Ingredient value, boolean output, int input) implements Widget {
        @Override public RecipeView.Ingredient ingredient(long cycle) { return this.value; }
    }
    public record GeneratedSlot(Bounds bounds, LongFunction<RecipeView.Ingredient> generator, boolean output, int input) implements Widget {
        @Override public RecipeView.Ingredient ingredient(long cycle) { return this.generator.apply(cycle); }
    }
    public record Tank(Bounds bounds, RecipeView.Ingredient value, CostFraction capacity, boolean output, int input) implements Widget {
        public Tank { if (capacity.numerator().signum() <= 0) throw new IllegalArgumentException("Tank capacity"); }
        @Override public RecipeView.Ingredient ingredient(long cycle) { return this.value; }
        @Override public void render(GuiGraphicsExtractor graphics, int x, int y, long cycle) {
            graphics.fill(x, y, x + this.bounds.width(), y + this.bounds.height(), 0xFF666666);
            var shown = this.value.valueAt(cycle);
            if (shown == null) return;
            int fill = (int) Math.min(this.bounds.height() - 2L,
                    shown.amount().multiply(CostFraction.of(this.bounds.height() - 2L, 1)).divide(this.capacity).ceil());
            if (fill > 0) Ingredients.render(graphics, shown, x + 1, y + this.bounds.height() - 1 - fill,
                    Math.max(1, this.bounds.width() - 2), fill, cycle);
        }
    }
    public record Text(Bounds bounds, Component text, int color) implements Widget {
        @Override public void render(GuiGraphicsExtractor graphics, int x, int y, long cycle) {
            var font = Minecraft.getInstance().font;
            var lines = font.split(this.text, this.bounds.width());
            for (int index = 0; index < Math.min(lines.size(), this.bounds.height() / 10); index++) {
                graphics.text(font, lines.get(index), x, y + index * 10, this.color);
            }
        }
        @Override public List<Component> tooltip() { return List.of(this.text); }
    }
    @FunctionalInterface public interface Drawable {
        void render(GuiGraphicsExtractor graphics, int x, int y, long cycle);
    }
    public record Draw(Bounds bounds, Drawable drawable) implements Widget {
        @Override public void render(GuiGraphicsExtractor graphics, int x, int y, long cycle) { this.drawable.render(graphics, x, y, cycle); }
    }
    public record Region(Bounds bounds, List<Component> tooltip, java.util.function.IntPredicate action) implements Widget {
        public Region { tooltip = List.copyOf(tooltip); }
        @Override public boolean click(int button) { return this.action.test(button); }
    }
}
