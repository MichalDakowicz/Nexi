package nexi.client.overlay;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.client.catalog.ItemCatalog;
import nexi.client.compat.WorkspaceScreens;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.screen.ItemBrowserScreen;
import nexi.core.grid.GridPage;
import nexi.core.grid.SidebarLayout;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.grid.SidebarSpace;
import nexi.client.search.SearchBox;
import nexi.client.search.SearchController;
import nexi.client.search.SearchHighlights;
import org.jspecify.annotations.Nullable;

/**
 * Native widgets supply clipboard, selection and keyboard navigation. Pre-input handlers consume sidebar
 * gestures before the container can treat a click on its item index as an outside click or inventory action.
 * State belongs to the open screen, and closing it releases the registry-dependent catalog snapshot.
 */
public final class InventorySidebar {
    private static @Nullable State state;

    private InventorySidebar() {}
    public static void clear() {
        SavedSidebar.clear();
        state = null;
        ViewerControls.clear();
    }

    public static void register() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(InventorySidebar::init);
        bus.addListener(InventorySidebar::background);
        bus.addListener(InventorySidebar::foreground);
        bus.addListener(InventorySidebar::click);
        bus.addListener(InventorySidebar::release);
        bus.addListener(InventorySidebar::drag);
        bus.addListener(InventorySidebar::scroll);
        bus.addListener(InventorySidebar::close);
    }

    private static void init(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        // Embedded workstation screens also fire Init.Post in local coordinates. Only the actual GUI
        // owner can replace global sidebar state; otherwise a child steals its parent's controls/captures.
        if (Minecraft.getInstance().gui.screen() != screen) {
            return;
        }
        if (!(screen instanceof AbstractContainerScreen<?>) && !(screen instanceof ItemBrowserScreen)) {
            return;
        }
        State previous = state != null && state.screen == screen ? state : null;
        State replacement = new State(screen, previous);
        state = replacement;
        SavedSidebar.init(screen);
        event.addListener(replacement.search);
        event.addListener(replacement.previous);
        event.addListener(replacement.next);
        replacement.relayout();
    }

    private static @Nullable State active(Screen screen) {
        State current = state;
        if (current == null || current.screen != screen) {
            return null;
        }
        current.relayout();
        return current;
    }

    /** Also used by the container mixin so native release cleanup sees the sidebar as an inside region. */
    public static boolean contains(Screen screen, double mouseX, double mouseY) {
        State current = active(screen);
        return ViewerControls.contains(screen, mouseX, mouseY) || current != null && current.space != null && current.space.contains(mouseX, mouseY)
                || SavedSidebar.contains(screen, mouseX, mouseY);
    }

    public static ItemStack hoveredItem(Screen screen, double mouseX, double mouseY) {
        State current = active(screen);
        int index = current == null || current.space == null ? -1 : current.space.itemAt(current.grid, mouseX, mouseY);
        return index < 0 ? SavedSidebar.hoveredItem(screen, mouseX, mouseY) : current.results.get(index).stack();
    }

    public static boolean searchFocused(Screen screen) {
        return state != null && state.screen == screen && state.search.isFocused();
    }

    public static nexi.client.library.SavedItems.@Nullable Display savedEntryAt(Screen screen, double x, double y) {
        State current = active(screen);
        int index = current == null || current.space == null ? -1 : current.space.itemAt(current.grid, x, y);
        return index < 0 ? null : current.results.get(index).saved();
    }

    public static nexi.core.ingredient.@Nullable IngredientValue hoveredValue(Screen screen, double mouseX, double mouseY) {
        State current = active(screen);
        int index = current == null || current.space == null ? -1 : current.space.itemAt(current.grid, mouseX, mouseY);
        var saved = SavedSidebar.entryAt(screen, mouseX, mouseY);
        return index >= 0 ? current.results.get(index).value() : saved == null ? null : saved.value();
    }

    public static @Nullable SearchBox searchBox(Screen screen) {
        State current = active(screen);
        return current == null ? null : current.search;
    }

    public static boolean ownsPress(Screen screen, int button) {
        return state != null && state.screen == screen && state.capturedButtons.contains(button)
                || SavedSidebar.ownsPress(screen, button);
    }

    public static List<Bounds> obstructions(Screen screen) {
        Bounds recipe = RecipeOverlay.bounds(screen);
        if (recipe != null) {
            List<Bounds> bounds = new ArrayList<>(List.of(recipe));
            bounds.addAll(RecipeOverlay.navigationBounds(screen));
            return List.copyOf(bounds);
        }
        List<Bounds> bounds = new ArrayList<>();
        if (screen instanceof AbstractContainerScreen<?> container) {
            bounds.add(new Bounds(container.getLeftPos(), container.getTopPos(), container.getImageWidth(), container.getImageHeight()));
            for (var slot : container.getMenu().slots) {
                if (slot.isActive()) {
                    bounds.add(new Bounds(container.getLeftPos() + slot.x - 1, container.getTopPos() + slot.y - 1, 18, 18));
                }
            }
        }
        for (var child : screen.children()) {
            if (child instanceof AbstractWidget widget && widget.visible && (state == null
                    || widget != state.search && widget != state.previous && widget != state.next)) {
                bounds.add(new Bounds(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()));
            }
        }
        bounds.addAll(WorkspaceScreens.exclusions(screen));
        bounds.addAll(ViewerControls.effects(screen));
        bounds.addAll(ViewerControls.controls(screen));
        return List.copyOf(bounds);
    }

    public static void renderForRecipes(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        background(new ScreenEvent.Render.Background(screen, graphics, mouseX, mouseY, partialTick));
        foreground(new ScreenEvent.Render.Foreground(screen, graphics, mouseX, mouseY, partialTick));
    }

    private static void background(ScreenEvent.Render.Background event) {
        State current = active(event.getScreen());
        if (current != null) {
            current.search.rendered = current.previous.rendered = current.next.rendered = false;
        }
    }

    private static void foreground(ScreenEvent.Render.Foreground event) {
        if (nexi.client.screen.SettingsOverlay.active(event.getScreen())) return;
        ViewerControls.render(event.getScreen(), event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
        if (nexi.client.library.LibraryConfig.DEVELOPER.get()) {
            event.getGuiGraphics().nextStratum();
            for (var bounds : obstructions(event.getScreen())) if (bounds.width() > 0 && bounds.height() > 0) {
                event.getGuiGraphics().outline(bounds.x(), bounds.y(), bounds.width(), bounds.height(), 0xCCFF55FF);
            }
        }
        SearchHighlights.render(event.getScreen(), event.getGuiGraphics());
        SavedSidebar.render(event.getScreen(), event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
        State current = active(event.getScreen());
        if (current == null || current.layout == null || current.space == null) {
            return;
        }
        SidebarLayout at = current.layout;
        long extractionStarted = System.nanoTime();
        GuiGraphicsExtractor graphics = event.getGuiGraphics();
        var font = Minecraft.getInstance().font;
        graphics.nextStratum();
        // Recipe-book screens can skip the normal native-widget pass while narrow and expanded. Render
        // any skipped controls here, without drawing controls twice on ordinary container screens.
        if (!current.search.rendered) {
            current.search.extractRenderState(graphics, event.getMouseX(), event.getMouseY(), event.getPartialTick());
        }
        if (!current.previous.rendered) {
            current.previous.extractRenderState(graphics, event.getMouseX(), event.getMouseY(), event.getPartialTick());
        }
        if (!current.next.rendered) {
            current.next.extractRenderState(graphics, event.getMouseX(), event.getMouseY(), event.getPartialTick());
        }
        for (int index = current.grid.firstIndex(); index < current.grid.endIndex(); index++) {
            int tile = current.space.physicalCell(index - current.grid.firstIndex());
            int x = at.gridX() + tile % at.columns() * SidebarLayout.CELL;
            int y = at.gridY() + tile / at.columns() * SidebarLayout.CELL;
            if (event.getMouseX() >= x && event.getMouseX() < x + SidebarLayout.CELL
                    && event.getMouseY() >= y && event.getMouseY() < y + SidebarLayout.CELL) {
                graphics.fill(x, y, x + SidebarLayout.CELL, y + SidebarLayout.CELL, 0x60FFFFFF);
            }
            if (nexi.client.library.LibraryConfig.SIDEBAR_THEME.get() == nexi.client.library.LibraryConfig.Theme.VANILLA)
                nexi.client.recipe.EmiGui.widget(graphics, x, y, 0, 0, 18, 18);
            current.results.get(index).render(graphics, x + 1, y + 1);
        }
        nexi.client.ViewerDiagnostics.render(System.nanoTime() - extractionStarted, current.grid.endIndex() - current.grid.firstIndex());
        String page = (nexi.client.ViewerDiagnostics.failed() ? "! " : "") + (current.grid.page() + 1) + "/" + current.grid.pageCount();
        if (at.header() && current.space.isFree(new Bounds(at.x() + 18, at.pagerY(), at.width() - 36, 16))) {
            graphics.centeredText(font, font.plainSubstrByWidth(page, at.width() - 36),
                    at.x() + at.width() / 2, at.pagerY() + 4, 0xFFFFFFFF);
        }
        int hovered = current.space.itemAt(current.grid, event.getMouseX(), event.getMouseY());
        if (RecipeOverlay.isOpen(event.getScreen())) {
            return;
        }
        if (hovered >= 0) {
            current.results.get(hovered).tooltip(graphics, event.getMouseX(), event.getMouseY());
        } else if (current.space.contains(event.getMouseX(), event.getMouseY()) && event.getMouseY() < at.gridY()) {
            graphics.setTooltipForNextFrame(Component.translatable("screen.nexi.page", current.grid.page() + 1,
                    current.grid.pageCount(), current.results.size()), event.getMouseX(), event.getMouseY());
        }
    }

    private static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        if (SavedSidebar.click(event)) {
            return;
        }
        State current = active(event.getScreen());
        if (current == null || current.space == null) {
            return;
        }
        var mouse = event.getMouseButtonEvent();
        if (!current.space.contains(mouse.x(), mouse.y())) {
            if (current.search.isFocused()) {
                current.screen.setFocused(null);
            }
            return;
        }
        var item = hoveredValue(event.getScreen(), mouse.x(), mouse.y());
        var saved = savedEntryAt(event.getScreen(), mouse.x(), mouse.y());
        if ((mouse.button() == 0 || mouse.button() == 1)
                && RecipeOverlay.open(event.getScreen(), item, mouse.button() == 1 || saved != null && saved.uses(),
                        mouse.button() == 1 || saved == null ? null : saved.recipe())) {
            RecipeOverlay.capture(event.getScreen(), mouse.button());
            event.setCanceled(true);
            return;
        }
        current.capturedButtons.add(mouse.button());
        if (current.search.isMouseOver(mouse.x(), mouse.y())) {
            current.search.mouseClicked(mouse, event.isDoubleClick());
            current.screen.setFocused(current.search);
            current.draggingText = mouse.button() == 0;
        } else {
            current.screen.setFocused(null);
            if (current.previous.isMouseOver(mouse.x(), mouse.y())) {
                current.previous.mouseClicked(mouse, event.isDoubleClick());
            } else if (current.next.isMouseOver(mouse.x(), mouse.y())) {
                current.next.mouseClicked(mouse, event.isDoubleClick());
            }
        }
        event.setCanceled(true);
    }

    private static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (SavedSidebar.release(event)) {
            return;
        }
        State current = active(event.getScreen());
        if (current != null && current.capturedButtons.remove(event.getButton())) {
            current.draggingText = false;
            current.search.mouseReleased(event.getMouseButtonEvent());
            event.setCanceled(true);
        }
        // Releases that started in native slots still reach the container. The outside-check mixin makes
        // the sidebar neutral space, letting vanilla finish quick-craft bookkeeping without dropping items.
    }

    private static void drag(ScreenEvent.MouseDragged.Pre event) {
        if (SavedSidebar.drag(event)) {
            return;
        }
        State current = active(event.getScreen());
        if (current != null && current.capturedButtons.contains(event.getMouseButton())) {
            if (current.draggingText) {
                current.search.mouseDragged(event.getMouseButtonEvent(), event.getDragX(), event.getDragY());
            }
            event.setCanceled(true);
        }
    }

    private static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (SavedSidebar.scroll(event)) {
            return;
        }
        State current = active(event.getScreen());
        if (current != null && current.space != null
                && current.space.contains(event.getMouseX(), event.getMouseY())) {
            if (event.getScrollDeltaY() != 0) {
                current.changePage(event.getScrollDeltaY() > 0 ? -1 : 1);
            }
            event.setCanceled(true);
        }
    }

    private static void close(ScreenEvent.Closing event) {
        SavedSidebar.close(event.getScreen());
        if (state != null && state.screen == event.getScreen()) {
            state = null;
        }
    }

    private static final class State {
        private final Screen screen;
        private List<ItemCatalog.Entry> catalog;
        private final SearchBox search;
        private final PageButton previous;
        private final PageButton next;
        private final Set<Integer> capturedButtons = new HashSet<>();
        private List<ItemCatalog.Entry> results;
        private GridPage grid;
        private @Nullable SidebarLayout layout;
        private @Nullable SidebarSpace space;
        private boolean draggingText;
        private int contentRevision = -1;
        private nexi.client.library.LibraryConfig.SidebarPage contentPage;

        private State(Screen screen, @Nullable State old) {
            this.screen = screen;
            this.catalog = old != null ? old.catalog : screen instanceof ItemBrowserScreen browser
                    ? browser.catalogSnapshot() : ItemCatalog.build(Minecraft.getInstance());
            if (old != null) {
                // A resize between press and release must not turn a captured sidebar gesture into a
                // native release outside the container, especially while the cursor carries an item.
                this.capturedButtons.addAll(old.capturedButtons);
            }
            this.results = SearchController.filter(this.catalog, ItemCatalog.Entry::document);
            this.grid = new GridPage(1, 1, this.results.size(), old == null ? 0 : old.grid.page());
            this.search = new SearchBox(0, 0, 160);
            this.search.onSearchChanged(() -> {
                this.results = SearchController.filter(this.catalog, ItemCatalog.Entry::document);
                this.grid = new GridPage(this.grid.columns(), this.grid.rows(), this.results.size(), 0);
                this.updateButtons();
            });
            this.previous = new PageButton("<", button -> this.changePage(-1));
            this.next = new PageButton(">", button -> this.changePage(1));
        }

        private void relayout() {
            var selected = nexi.client.library.LibraryConfig.INDEX_PAGE.get();
            int contentRevision = selected == nexi.client.library.LibraryConfig.SidebarPage.CRAFTABLES
                    ? nexi.client.recipe.Craftables.revision(this.screen) : nexi.client.library.SavedItems.revision();
            List<ItemCatalog.Entry> fresh;
            if (selected == nexi.client.library.LibraryConfig.SidebarPage.INDEX) fresh = ItemCatalog.build(Minecraft.getInstance());
            else if (selected == this.contentPage && contentRevision == this.contentRevision) fresh = this.catalog;
            else {
                var entries = selected == nexi.client.library.LibraryConfig.SidebarPage.NONE ? List.<nexi.client.library.SavedItems.Display>of()
                        : selected == nexi.client.library.LibraryConfig.SidebarPage.CRAFTABLES ? nexi.client.recipe.Craftables.entries()
                        : nexi.client.library.SavedItems.entries(nexi.client.library.LibraryConfig.savedSource(selected));
                fresh = entries.stream().map(ItemCatalog.Entry::saved).toList();
            }
            this.contentPage = selected; this.contentRevision = contentRevision;
            if (this.catalog != fresh) {
                this.catalog = fresh;
                this.results = SearchController.filter(this.catalog, ItemCatalog.Entry::document);
                this.grid = new GridPage(this.grid.columns(), this.grid.rows(), this.results.size(), this.grid.page());
                this.updateButtons();
            }
            Bounds recipePage = RecipeOverlay.bounds(this.screen);
            AbstractContainerScreen<?> container = this.screen instanceof AbstractContainerScreen<?> nativeScreen ? nativeScreen : null;
            if (recipePage != null || container != null) this.search.synchronize();
            if (recipePage == null && container == null) {
                // The standalone browser owns its full grid until recipe lookup opens. Keep the same
                // attached sidebar controls hidden, so entering a recipe needs no new screen or widget init.
                this.layout = null;
                this.space = null;
                this.search.visible = this.previous.visible = this.next.visible = false;
                this.updateButtons();
                return;
            }
            int right = recipePage == null ? container.getLeftPos() + container.getImageWidth()
                    : recipePage.x() + recipePage.width();
            List<Bounds> exclusions = new ArrayList<>();
            if (recipePage != null) {
                exclusions.add(recipePage);
                exclusions.addAll(RecipeOverlay.navigationBounds(this.screen));
            } else {
                exclusions.addAll(obstructions(this.screen));
            }
            Bounds occupied = recipePage != null ? recipePage : new Bounds(container.getLeftPos(), container.getTopPos(), container.getImageWidth(), container.getImageHeight());
            SidebarLayout replacement = nexi.client.library.LibraryConfig.sidebar(false, this.screen.width, this.screen.height, occupied).orElse(null);
            if (Objects.equals(this.layout, replacement) && this.space != null
                    && this.space.exclusions().equals(exclusions)) {
                return;
            }
            this.layout = replacement;
            this.space = replacement == null ? null : new SidebarSpace(replacement, exclusions);
            boolean visible = this.space != null && this.space.capacity() > 0;
            this.search.visible = this.previous.visible = this.next.visible = visible;
            if (!visible) {
                this.layout = null;
                this.space = null;
                if (this.search.isFocused()) {
                    this.screen.setFocused(null);
                }
            } else {
                this.grid = new GridPage(this.space.capacity(), 1, this.results.size(), this.grid.page());
                Bounds searchBounds = this.space.searchBounds();
                this.search.setX(searchBounds.x());
                this.search.setY(searchBounds.y());
                this.search.setWidth(Math.max(1, searchBounds.width()));
                this.search.visible = searchBounds.width() > 0;
                this.previous.setX(replacement.x());
                this.previous.setY(replacement.pagerY());
                this.next.setX(replacement.x() + replacement.width() - 16);
                this.next.setY(replacement.pagerY());
                this.previous.visible = replacement.header() && this.space.isFree(new Bounds(this.previous.getX(), this.previous.getY(), 16, 16));
                this.next.visible = replacement.header() && this.space.isFree(new Bounds(this.next.getX(), this.next.getY(), 16, 16));
                if (!this.search.visible && this.search.isFocused()) {
                    this.screen.setFocused(null);
                }
            }
            this.updateButtons();
        }

        private void changePage(int delta) {
            this.grid = new GridPage(this.grid.columns(), this.grid.rows(), this.results.size(), this.grid.page() + delta);
            this.updateButtons();
        }

        private void updateButtons() {
            this.previous.active = this.previous.visible && this.grid.page() > 0;
            this.next.active = this.next.visible && this.grid.page() + 1 < this.grid.pageCount();
        }
    }

    private static final class PageButton extends Button {
        private boolean rendered;
        private final boolean left;

        private PageButton(String label, OnPress action) {
            super(0, 0, 16, 16, Component.literal(label), action, DEFAULT_NARRATION);
            this.left = label.equals("<");
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            this.rendered = true;
            this.extractDefaultSprite(graphics);
            int color = this.active ? 0xFFFFFFFF : 0xFF777777;
            for (int row = 0; row < 7; row++) {
                int length = 4 - Math.abs(row - 3);
                int x = this.getX() + (this.left ? 9 - length : 6);
                int y = this.getY() + 5 + row;
                graphics.fill(x, y, x + length, y + 1, color);
            }
        }
    }
}
