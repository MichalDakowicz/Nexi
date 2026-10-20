package nexi.api.client;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import nexi.core.grid.SidebarLayout.Bounds;

/** Hooks receive the real outer screen. Coordinates are GUI pixels; every ghost target is re-read on drop. */
public interface ScreenHooks {
    boolean supports(Screen screen);
    default List<Bounds> exclusions(Screen screen) { return List.of(); }
    default ItemStack hovered(Screen screen, double x, double y) { return ItemStack.EMPTY; }
    default nexi.core.ingredient.IngredientValue hoveredIngredient(Screen screen, double x, double y) { return null; }
    default boolean textFocused(Screen screen) { return false; }
    default List<ItemTarget> itemTargets(Screen screen, ItemStack stack) { return List.of(); }
    default List<IngredientTarget> ingredientTargets(Screen screen, nexi.core.ingredient.IngredientValue value) { return List.of(); }

    /** Exact typed ghost values. Fluids retain components/amount and never become bucket items. */
    record IngredientTarget(Bounds bounds, Predicate<nexi.core.ingredient.IngredientValue> accepts,
            Consumer<nexi.core.ingredient.IngredientValue> accept) {
        public IngredientTarget {
            java.util.Objects.requireNonNull(bounds);
            java.util.Objects.requireNonNull(accepts);
            java.util.Objects.requireNonNull(accept);
        }
    }

    /** Items only. A fluid is never converted into its bucket as a ghost-filter shortcut. */
    record ItemTarget(Bounds bounds, Predicate<ItemStack> accepts, Consumer<ItemStack> accept) {
        public ItemTarget {
            java.util.Objects.requireNonNull(bounds);
            java.util.Objects.requireNonNull(accepts);
            java.util.Objects.requireNonNull(accept);
        }
    }
}
