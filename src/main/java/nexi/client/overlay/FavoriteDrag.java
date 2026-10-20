package nexi.client.overlay;

import java.nio.file.Path;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.client.library.SavedItems;
import nexi.client.recipe.RecipeCatalog;
import nexi.core.library.FavoriteGesture;
import org.jspecify.annotations.Nullable;

/** Ghost gestures only: no carried-stack mutation, slot click, or inventory packet. */
public final class FavoriteDrag {
    private static @Nullable State state;
    private FavoriteDrag() {}
    public static void clear() { state = null; }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, FavoriteDrag::render);
        NeoForge.EVENT_BUS.addListener(FavoriteDrag::close);
        NeoForge.EVENT_BUS.addListener(FavoriteDrag::resize);
        NeoForge.EVENT_BUS.addListener(FavoriteDrag::logout);
    }

    public static boolean press(ScreenEvent.MouseButtonPressed.Pre event, SavedItems.@Nullable Display entry,
            Runnable click) {
        var mouse = event.getMouseButtonEvent();
        var client = Minecraft.getInstance();
        if (state != null || mouse.button() != 0 || mouse.hasShiftDown() || mouse.hasControlDown() || mouse.hasAltDown()
                || entry == null || entry.planned() != null || !nexi.client.ingredient.Ingredients.available(entry.value())
                || client.player == null || !client.player.containerMenu.getCarried().isEmpty()) return false;
        state = new State(event.getScreen(), client.level, client.player.containerMenu, SavedItems.scopeIdentity(),
                RecipeCatalog.revision(), SavedItems.Display.of(entry.value(), entry.recipe(), entry.uses()),
                SavedSidebar.persistentAt(event.getScreen(), mouse.x(), mouse.y()),
                new FavoriteGesture(mouse.x(), mouse.y()), click);
        event.getScreen().setFocused(null);
        event.setCanceled(true);
        return true;
    }

    private static boolean valid(State value) {
        var client = Minecraft.getInstance();
        return client.level == value.level && client.player != null && client.player.containerMenu == value.menu
                && value.menu.getCarried().isEmpty() && Objects.equals(value.scope, SavedItems.scopeIdentity())
                && value.revision == RecipeCatalog.revision();
    }

    public static boolean release(ScreenEvent.MouseButtonReleased.Pre event) {
        State value = state;
        if (value == null || value.screen != event.getScreen() || event.getButton() != 0) return false;
        state = null;
        if (!valid(value)) value.gesture.cancel();
        var mouse = event.getMouseButtonEvent();
        var result = value.gesture.release(mouse.x(), mouse.y());
        if (result == FavoriteGesture.Result.CLICK) value.click.run();
        else if (result == FavoriteGesture.Result.DROP) {
            if (!nexi.client.recipe.RecipeOverlay.isOpen(value.screen)
                    && nexi.client.integration.NexiPlugins.drop(value.screen, value.entry.value(), mouse.x(), mouse.y())) {
                // The integration owns this ghost drop. Do not also remove a dragged favorite.
            } else if (SavedSidebar.favoritesAt(value.screen, mouse.x(), mouse.y())) {
                SavedItems.moveFavorite(value.entry, SavedSidebar.entryAt(value.screen, mouse.x(), mouse.y()), false);
            } else if (value.fromFavorites && !InventorySidebar.contains(value.screen, mouse.x(), mouse.y())) {
                SavedItems.moveFavorite(value.entry, null, true);
            }
        }
        event.setCanceled(true);
        return true;
    }

    public static boolean drag(ScreenEvent.MouseDragged.Pre event) {
        State value = state;
        if (value == null || value.screen != event.getScreen() || event.getMouseButton() != 0) return false;
        if (!valid(value)) value.gesture.cancel();
        boolean wasDragging = value.gesture.dragging();
        value.gesture.move(event.getMouseX(), event.getMouseY());
        if (!wasDragging && value.gesture.dragging()) nexi.client.recipe.RecipeOverlay.dismiss(value.screen);
        if (!wasDragging && value.gesture.dragging()
                && nexi.client.integration.NexiPlugins.targets(value.screen, value.entry.value()).isEmpty()) {
            SavedSidebar.showFavorites(value.screen);
        }
        event.setCanceled(true);
        return true;
    }

    public static boolean cancel(Screen screen) {
        if (state == null || state.screen != screen) return false;
        state.gesture.cancel();
        return true;
    }

    public static boolean active(Screen screen) { return state != null && state.screen == screen; }

    private static void close(ScreenEvent.Closing event) {
        if (state != null && state.screen == event.getScreen()) state = null;
    }

    private static void resize(ScreenEvent.Init.Post event) { cancel(event.getScreen()); }

    private static void logout(net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut event) {
        state = null;
    }

    private static void render(ScreenEvent.Render.Post event) {
        State value = state;
        if (value == null || value.screen != event.getScreen()) return;
        if (!valid(value)) value.gesture.cancel();
        if (!value.gesture.dragging()) return;
        var graphics = event.getGuiGraphics();
        graphics.nextStratum();
        SavedSidebar.renderInsertion(value.screen, graphics, event.getMouseX(), event.getMouseY());
        if (!nexi.client.recipe.RecipeOverlay.isOpen(value.screen)) {
            for (var target : nexi.client.integration.NexiPlugins.targets(value.screen, value.entry.value())) {
                var bounds = target.bounds();
                graphics.fill(bounds.x(), bounds.y(), bounds.x() + bounds.width(), bounds.y() + bounds.height(),
                        bounds.contains(event.getMouseX(), event.getMouseY()) ? 0x8077FF77 : 0x4077FF77);
            }
        }
        nexi.client.ingredient.Ingredients.render(graphics, value.entry.value(), event.getMouseX() - 8, event.getMouseY() - 8, 16, 16, System.currentTimeMillis() / 1000);
        graphics.nextStratum();
        String key = SavedSidebar.favoritesAt(value.screen, event.getMouseX(), event.getMouseY())
                ? "screen.nexi.favorite_drop" : value.fromFavorites
                && !InventorySidebar.contains(value.screen, event.getMouseX(), event.getMouseY())
                ? "screen.nexi.favorite_drag_remove" : "screen.nexi.favorite_drag_cancel";
        graphics.text(Minecraft.getInstance().font, Component.translatable(key),
                Math.max(0, Math.min(event.getMouseX() + 12, value.screen.width - 150)),
                Math.max(0, Math.min(event.getMouseY() + 12, value.screen.height - 12)), 0xFFFFFFFF, true);
    }

    private record State(Screen screen, ClientLevel level, AbstractContainerMenu menu, @Nullable Path scope,
            int revision, SavedItems.Display entry, boolean fromFavorites, FavoriteGesture gesture, Runnable click) {}
}
