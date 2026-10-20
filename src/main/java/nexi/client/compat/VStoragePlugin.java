package nexi.client.compat;

import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.api.client.NexiPlugin;
import nexi.api.client.NexiRegistry;
import nexi.api.client.RecipeHandler;
import nexi.api.client.ScreenHooks;
import nexi.client.recipe.RecipeView;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.recipe.IngredientAllocation.Supply;
import vstorage.client.screen.ItemDropTarget;
import vstorage.client.screen.SearchBridge;

/** A real workspace consumer exercises the same public hooks available to third-party integrations. */
final class VStoragePlugin implements NexiPlugin, ScreenHooks, RecipeHandler {
    @Override public String id() { return "nexi:vstorage"; }
    @Override public void initialize() {
        // SearchBridge is single-owner. JEI's explicitly installed integration keeps ownership when present.
        if (!ModList.get().isLoaded("jei")) SearchBridge.connect(nexi.api.client.NexiRuntime::search,
                nexi.api.client.NexiRuntime::search);
    }
    @Override public void register(NexiRegistry registry) { registry.screens(this); registry.recipeHandler(this); }
    @Override public boolean supports(Screen screen) { return true; }
    @Override public List<Bounds> exclusions(Screen screen) { return VStorageScreens.exclusions(screen); }
    @Override public ItemStack hovered(Screen screen, double x, double y) { return VStorageScreens.hovered(screen, x, y); }
    @Override public boolean textFocused(Screen screen) { return VStorageScreens.textFocused(screen); }
    @Override public List<ItemTarget> itemTargets(Screen screen, ItemStack stack) {
        List<ItemDropTarget.Zone> zones = screen instanceof ItemDropTarget target ? target.itemDropZones() : List.of();
        if (zones.isEmpty() && ModList.get().isLoaded("sophisticatedcore")) {
            var tab = VStorageBackpacks.tab(screen);
            if (tab != null) zones = tab.itemDropZones();
        }
        return zones.stream().map(zone -> new ItemTarget(new Bounds(zone.area().getX(), zone.area().getY(),
                zone.area().getWidth(), zone.area().getHeight()), item -> !item.isEmpty(),
                item -> zone.accept().accept(ItemResource.of(item)))).toList();
    }
    @Override public Transfer transfer(Screen screen, RecipeView recipe, long cycle, int requestedSets) {
        var transfer = VStorageScreens.transfer(screen, recipe, cycle, requestedSets);
        return transfer == null ? null : new Transfer(transfer.enabled(), transfer.hint(), transfer.action());
    }
    @Override public List<Supply<ItemResource>> stock(Screen screen, RecipeView recipe) { return VStorageScreens.stock(screen, recipe); }
}
