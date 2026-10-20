package nexi.client.compat;

import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.neoforged.fml.ModList;
import nexi.client.recipe.RecipeView;
import nexi.core.grid.SidebarLayout.Bounds;
import org.jspecify.annotations.Nullable;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.IngredientAllocation.Supply;

/** Optional integrations load only after their owning mod is present. No common entrypoint reaches here. */
public final class WorkspaceScreens {
    private WorkspaceScreens() {}

    public static void register() {
        if (ModList.get().isLoaded("jei")) nexi.client.integration.NexiPlugins.add(new JeiBridge());
        if (ModList.get().isLoaded("aetherial")) nexi.client.integration.NexiPlugins.add(new AetherialPlugin());
        if (ModList.get().isLoaded("vpipes")) nexi.client.integration.NexiPlugins.add(new VPipesPlugin());
        if (ModList.get().isLoaded("vstorage")) {
            VStorageAutoFill.register();
            nexi.client.integration.NexiPlugins.add(new VStoragePlugin());
        }
    }

    public static void cancelPendingFill() {
        if (ModList.get().isLoaded("vstorage")) VStorageAutoFill.cancel();
    }

    public static List<Bounds> exclusions(Screen screen) {
        return nexi.client.integration.NexiPlugins.exclusions(screen);
    }

    public static ItemStack hovered(Screen screen, double x, double y) {
        return nexi.client.integration.NexiPlugins.hovered(screen, x, y);
    }

    public static boolean textFocused(Screen screen) {
        return nexi.client.integration.NexiPlugins.textFocused(screen);
    }

    public record Transfer(boolean enabled, Component hint, Runnable action) {}

    public static @Nullable List<Supply<ItemResource>> stock(Screen screen, RecipeView recipe) {
        return nexi.client.integration.NexiPlugins.stock(screen, recipe);
    }

    public static @Nullable Transfer transfer(Screen screen, RecipeView recipe, long cycle) {
        return transfer(screen, recipe, cycle, 0);
    }

    public static @Nullable Transfer transfer(Screen screen, RecipeView recipe, long cycle, int requestedSets) {
        var transfer = nexi.client.integration.NexiPlugins.transfer(screen, recipe, cycle, requestedSets);
        return transfer == null ? null : new Transfer(transfer.enabled(), transfer.hint(), transfer.action());
    }
}
