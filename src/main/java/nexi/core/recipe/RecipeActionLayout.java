package nexi.core.recipe;

import nexi.core.grid.SidebarLayout.Bounds;

/** A footer inside each recipe row keeps controls independent of recipe width and viewport edges. */
public record RecipeActionLayout(Bounds screenshot, Bounds favorite, Bounds tree, Bounds fill) {
    public static final int HEIGHT = 16;

    public static RecipeActionLayout below(Bounds recipe) {
        int y = recipe.y() + recipe.height() + 4;
        int x = recipe.x();
        return new RecipeActionLayout(new Bounds(x, y, 12, 12), new Bounds(x + 14, y, 12, 12),
                new Bounds(x + 28, y, 12, 12), new Bounds(x + Math.max(42, recipe.width() - 12), y, 12, 12));
    }
}
