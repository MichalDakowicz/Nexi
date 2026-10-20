package nexi.api.client;

import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.client.recipe.RecipeView;
import nexi.core.recipe.IngredientAllocation.Supply;
import org.jspecify.annotations.Nullable;

/** Client previews only. Actions must use their mod's authenticated, server-validated transfer protocol. */
public interface RecipeHandler {
    record Transfer(boolean enabled, Component hint, Runnable action) {}
    @Nullable Transfer transfer(Screen screen, RecipeView recipe, long cycle, int requestedSets);
    default @Nullable List<Supply<ItemResource>> stock(Screen screen, RecipeView recipe) { return null; }
}
