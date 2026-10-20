package nexi.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import nexi.Nexi;
import nexi.client.overlay.InventorySidebar;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.library.LibraryConfig;
import nexi.client.library.SavedItems;
import nexi.client.compat.WorkspaceScreens;

/**
 * A separate entrypoint keeps future screen and rendering dependencies out of dedicated-server classloading.
 * A common constructor that branches on the environment would still risk linking client types on a server.
 */
@Mod(value = Nexi.MOD_ID, dist = Dist.CLIENT)
public final class NexiClient {
    public NexiClient(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, LibraryConfig.SPEC);
        nexi.client.library.ConfigProfiles.register(modBus);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        SavedItems.register();
        nexi.client.library.CraftHistory.register(modBus);
        nexi.client.library.SavedRecipeDefaults.register();
        nexi.client.search.SearchController.register(modBus);
        NexiBrowserKey.register(modBus);
        RecipeCatalog.register();
        nexi.client.recipe.MobDropRecipes.register(modBus);
        nexi.client.data.ViewerResources.register(modBus);
        nexi.client.overlay.ViewerControls.register();
        nexi.client.screen.SettingsOverlay.register();
        RecipeOverlay.register(modBus);
        InventorySidebar.register();
        nexi.client.overlay.FavoriteDrag.register();
        WorkspaceScreens.register();
        NexiCommands.register();
        modBus.addListener(NexiClient::setup);
    }

    private static void setup(FMLClientSetupEvent event) {
        Nexi.LOGGER.info("NEXI item browser ready");
    }
}
