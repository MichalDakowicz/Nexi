package nexi.client.search;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import nexi.Nexi;
import nexi.client.compat.WorkspaceScreens;
import nexi.client.library.LibraryConfig;
import nexi.client.overlay.InventorySidebar;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.screen.ItemBrowserScreen;
import nexi.core.search.SearchDocument;
import nexi.core.search.SearchHistory;
import nexi.core.search.SearchQuery;
import nexi.core.search.SearchSession;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** Shared detached search state; no screen, menu, item or world references outlive their owner. */
public final class SearchController {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Nexi.id("main"));
    private static final KeyMapping FOCUS = new KeyMapping("key.nexi.focus_search", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
    private static final KeyMapping CLEAR = new KeyMapping("key.nexi.clear_search", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
    private static final Set<Integer> pressed = new HashSet<>();
    private static final SearchSession session = new SearchSession(36);
    private record Indexed(List<?> source, nexi.core.search.SearchIndex<?> index) {}
    private static final java.util.ArrayDeque<Indexed> indexes = new java.util.ArrayDeque<>();
    public static void invalidate() { indexes.clear(); }

    private SearchController() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> { event.register(FOCUS); event.register(CLEAR); });
        var bus = NeoForge.EVENT_BUS;
        // Register before recipe shortcuts: Escape/Enter first finish search, and typing never navigates a modal.
        bus.addListener(EventPriority.HIGHEST, SearchController::key);
        bus.addListener(EventPriority.HIGHEST, SearchController::character);
        bus.addListener(EventPriority.HIGHEST, SearchController::release);
        bus.addListener(EventPriority.HIGHEST, SearchController::clickBinding);
        bus.addListener((ScreenEvent.Closing event) -> pressed.clear());
    }

    public static String text() { return session.text(); }
    public static boolean highlighting() { return session.highlighting(); }
    public static void toggleHighlight() { session.toggleHighlight(); }
    public static SearchQuery.Issue feedback() { return session.feedback(); }
    public static SearchHistory history() { return session.history(); }
    public static int revision() { updateOptions(); return session.revision(); }
    public static SearchQuery query() { updateOptions(); return session.query(); }

    public static void edit(String replacement, boolean navigation) {
        session.edit(replacement, navigation);
    }

    private static void updateOptions() {
        var replacement = new SearchQuery.Options(LibraryConfig.SEARCH_MOD.get(), LibraryConfig.SEARCH_TAGS.get(),
                LibraryConfig.SEARCH_TOOLTIP.get());
        session.options(replacement);
    }

    @SuppressWarnings("unchecked")
    public static <T> List<T> filter(List<T> values, Function<T, SearchDocument> document) {
        updateOptions();
        var cached = indexes.stream().filter(entry -> entry.source() == values).findFirst().orElse(null);
        if (cached == null) {
            cached = new Indexed(values, new nexi.core.search.SearchIndex<>(values, document));
            indexes.addFirst(cached); while (indexes.size() > 3) indexes.removeLast();
        }
        int revision = session.revision();
        var result = ((nexi.core.search.SearchIndex<T>) cached.index()).search(session.query(), () -> session.revision() != revision);
        if (result == null) return List.of();
        session.feedback(result.issue());
        return result.items();
    }

    public static @Nullable SearchBox box(Screen screen) {
        SearchBox sidebar = InventorySidebar.searchBox(screen);
        if (sidebar != null && sidebar.visible) return sidebar;
        return screen instanceof ItemBrowserScreen browser && !RecipeOverlay.isOpen(screen) ? browser.searchBox() : null;
    }

    public static @Nullable Component hintAt(Screen screen, double x, double y) {
        var box = box(screen);
        return box != null && box.isMouseOver(x, y) ? box.help() : null;
    }

    private static boolean otherText(GuiEventListener listener, SearchBox own, int depth) {
        if (listener instanceof EditBox edit && edit != own && edit.isFocused()) return true;
        return depth > 0 && listener instanceof ContainerEventHandler parent && parent.getFocused() != null
                && otherText(parent.getFocused(), own, depth - 1);
    }

    private static void focus(Screen screen, SearchBox box) {
        if (box.isFocused()) { screen.setFocused(null); box.setFocused(false); }
        else { screen.setFocused(box); box.setFocused(true); box.moveCursorToEnd(false); box.setHighlightPos(0); }
    }

    private static void key(ScreenEvent.KeyPressed.Pre event) {
        Screen screen = event.getScreen();
        if (nexi.client.screen.SettingsOverlay.active(screen)) return;
        SearchBox box = box(screen);
        if (box == null) return;
        box.synchronize();
        if (pressed.contains(event.getKeyCode())) { event.setCanceled(true); return; }
        if (FOCUS.matches(event.getKeyEvent())) {
            if (pressed.add(event.getKeyCode())) focus(screen, box);
            event.setCanceled(true);
            return;
        }
        if (CLEAR.matches(event.getKeyEvent()) && !otherText(screen, box, 16) && !WorkspaceScreens.textFocused(screen)) {
            if (pressed.add(event.getKeyCode())) box.setValue("");
            event.setCanceled(true);
            return;
        }
        if (!box.isFocused()) return;
        int key = event.getKeyCode();
        if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER
                || key == GLFW.GLFW_KEY_TAB) {
            screen.setFocused(null);
            box.setFocused(false);
            pressed.add(key);
        } else box.keyPressed(event.getKeyEvent());
        event.setCanceled(true);
    }

    private static void character(ScreenEvent.CharacterTyped.Pre event) {
        if (nexi.client.screen.SettingsOverlay.active(event.getScreen())) return;
        var box = box(event.getScreen());
        if (box != null && box.isFocused()) {
            // A newly focused field must not receive the printable character belonging to its own
            // focus/clear shortcut. Keep suppression through release, including native key-repeat chars.
            if (pressed.isEmpty()) box.charTyped(event.getCharacterEvent());
            event.setCanceled(true);
        }
    }

    private static void release(ScreenEvent.KeyReleased.Pre event) {
        if (pressed.remove(event.getKeyCode())) event.setCanceled(true);
    }

    private static void clickBinding(ScreenEvent.MouseButtonPressed.Pre event) {
        var screen = event.getScreen();
        if (nexi.client.screen.SettingsOverlay.active(screen)) return;
        var box = box(screen);
        if (box == null) return;
        var mouse = event.getMouseButtonEvent();
        boolean focus = FOCUS.matchesMouse(mouse);
        boolean clear = CLEAR.matchesMouse(mouse) && !otherText(screen, box, 16) && !WorkspaceScreens.textFocused(screen);
        if (!focus && !clear) return;
        if (focus) focus(screen, box); else box.setValue("");
        RecipeOverlay.capture(screen, mouse.button());
        event.setCanceled(true);
    }
}
