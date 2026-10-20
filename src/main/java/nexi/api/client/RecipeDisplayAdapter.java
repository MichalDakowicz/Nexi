package nexi.api.client;

import java.util.List;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import nexi.client.recipe.RecipeView;
import org.jspecify.annotations.Nullable;

/** Called only for native display types not handled by NEXI. Empty list means unsupported. */
@FunctionalInterface
public interface RecipeDisplayAdapter {
    List<RecipeView> adapt(String stableId, RecipeDisplay display, ContextMap context, @Nullable Recipe<?> original);
}
