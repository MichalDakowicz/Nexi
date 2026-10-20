package nexi.client.overlay;

import java.util.List;
import java.util.ArrayList;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ScreenEvent;
import nexi.client.library.SavedItems;
import nexi.client.library.LibraryConfig;
import nexi.client.catalog.ItemCatalog;
import nexi.client.search.SearchController;
import nexi.client.recipe.EmiGui;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.recipe.RecipeView;
import nexi.client.recipe.RecipeFiller;
import nexi.client.recipe.CraftingPlan;
import nexi.client.recipe.Craftables;
import nexi.core.recipe.SavedRecipeAction;
import net.minecraft.client.input.MouseButtonEvent;
import nexi.core.grid.GridPage;
import nexi.core.grid.SidebarLayout;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.grid.SidebarSpace;
import nexi.core.recipe.CapturedButtons;
import org.jspecify.annotations.Nullable;

/** EMI's transparent left item list, with favorites/history pages and local native-control exclusions. */
public final class SavedSidebar {
    private static @Nullable Screen owner;
    private static final CapturedButtons captured = new CapturedButtons();
    private static int source;
    private static int craftableRevision = -1;
    private static int page;
    private static int revision = -1;
    private static int planRevision = -1;
    private static int searchRevision = -1;
    private static boolean searchSaved;
    private static List<SavedItems.Display> entries = List.of();
    private static List<SavedItems.Display> subentries = List.of();
    private static LibraryConfig.SidebarPage subpage = LibraryConfig.SidebarPage.NONE;
    private static int subRevision = -1;
    private static int indexRevision = -1;
    private static @Nullable SidebarLayout layout;
    private static @Nullable SidebarSpace space;
    private static GridPage grid = new GridPage(1, 1, 0, 0);

    private SavedSidebar() {}

    public static void init(Screen screen) {
        SavedItems.enterScreen();
        source = SavedItems.sidebarSource();
        if (owner != screen) {
            captured.clear();
            page = 0;
        }
        owner = screen;
        revision = -1;
        searchRevision = -1;
        refresh(screen);
    }

    public static void close(Screen screen) {
        if (owner == screen) {
            Craftables.close(screen);
            owner = null;
            captured.clear();
            entries = List.of();
            subentries = List.of();
            layout = null;
            space = null;
        }
    }

    public static void clear() { if (owner != null) close(owner); }

    private static void refresh(Screen screen) {
        if (owner != screen) {
            return;
        }
        int currentSearchRevision = SearchController.revision();
        int currentPlanRevision = CraftingPlan.revision();
        var nextSubpage = LibraryConfig.SAVED_SUBPANEL.get();
        int currentIndexRevision = source == 4 || nextSubpage == LibraryConfig.SidebarPage.INDEX ? nexi.client.recipe.RecipeCatalog.revision() : -1;
        int currentCraftableRevision = source == 2 || nextSubpage == LibraryConfig.SidebarPage.CRAFTABLES ? Craftables.revision(screen) : -1;
        boolean searchEnabled = source == 2 || source == 4 || LibraryConfig.SEARCH_SAVED_ITEMS.get();
        if (revision != SavedItems.revision() || planRevision != currentPlanRevision || craftableRevision != currentCraftableRevision
                || searchRevision != currentSearchRevision || searchSaved != searchEnabled || subpage != nextSubpage || indexRevision != currentIndexRevision) {
            var combined = new ArrayList<>(content(screen, source));
            if (source == 0) combined.addAll(CraftingPlan.entries());
            entries = List.copyOf(combined);
            subpage = nextSubpage;
            subentries = subpage == LibraryConfig.SidebarPage.NONE ? List.of() : content(screen, LibraryConfig.savedSource(subpage));
            if (searchEnabled) {
                var documents = new java.util.IdentityHashMap<SavedItems.Display, nexi.core.search.SearchDocument>();
                var candidates = new ArrayList<SavedItems.Display>();
                for (var entry : entries) {
                    try {
                        documents.put(entry, nexi.client.ingredient.Ingredients.describe(entry.value()));
                        candidates.add(entry);
                    } catch (RuntimeException exception) {
                        // A bad custom tooltip/name only omits this search candidate; saved data is untouched.
                    }
                }
                // Saved rows have their own bounded scan. Never replace the index's work-limit error
                // merely because the shorter favorite list finished successfully.
                entries = SearchController.query().scan(candidates, documents::get).items();
            }
            if (LibraryConfig.SEARCH_SAVED_ITEMS.get() || subpage == LibraryConfig.SidebarPage.INDEX || subpage == LibraryConfig.SidebarPage.CRAFTABLES) {
                subentries = SearchController.query().scan(subentries, entry -> nexi.client.ingredient.Ingredients.describe(entry.value())).items();
            }
            if (searchSaved != searchEnabled || searchEnabled && searchRevision != currentSearchRevision) page = 0;
            revision = SavedItems.revision();
            planRevision = currentPlanRevision;
            craftableRevision = currentCraftableRevision;
            searchRevision = currentSearchRevision;
            searchSaved = searchEnabled;
            indexRevision = currentIndexRevision;
        }
        Bounds recipe = RecipeOverlay.bounds(screen);
        Bounds occupied = recipe != null ? recipe : screen instanceof AbstractContainerScreen<?> container
                ? new Bounds(container.getLeftPos(), container.getTopPos(), container.getImageWidth(), container.getImageHeight())
                : new Bounds(0, 0, screen.width, screen.height);
        SidebarLayout replacement = LibraryConfig.sidebar(true, screen.width, screen.height, occupied).orElse(null);
        List<Bounds> exclusions = InventorySidebar.obstructions(screen);
        if (!java.util.Objects.equals(layout, replacement) || space == null || !space.exclusions().equals(exclusions)) {
            layout = replacement;
            space = layout == null ? null : new SidebarSpace(layout, exclusions, false);
        }
        if (space != null && space.capacity() > 0) {
            int capacity = space.capacity();
            int total = entries.size();
            if (subpage != LibraryConfig.SidebarPage.NONE && capacity >= 4) {
                int first = capacity / 2, second = capacity - first;
                total = Math.max((entries.size() + first - 1) / first, (subentries.size() + second - 1) / second) * capacity;
            }
            grid = new GridPage(capacity, 1, total, page);
            page = grid.page();
        } else {
            space = null;
        }
    }

    public static boolean contains(Screen screen, double x, double y) {
        refresh(screen);
        return owner == screen && space != null && space.contains(x, y);
    }

    public static SavedItems.@Nullable Display entryAt(Screen screen, double x, double y) {
        refresh(screen);
        int index = owner == screen && space != null ? space.itemAt(grid, x, y) : -1;
        return index < 0 ? null : displayAt(index);
    }

    private static List<SavedItems.Display> content(Screen screen, int pageSource) {
        if (pageSource == 2) return Craftables.entries();
        if (pageSource == 4) return ItemCatalog.build(Minecraft.getInstance()).stream().map(entry -> SavedItems.Display.of(entry.value(), null, false)).toList();
        return SavedItems.entries(pageSource);
    }
    private static boolean secondPanel(int virtualIndex) {
        return subpage != LibraryConfig.SidebarPage.NONE && space != null && space.capacity() >= 4
                && virtualIndex - grid.firstIndex() >= space.capacity() / 2;
    }
    private static SavedItems.@Nullable Display displayAt(int virtualIndex) {
        if (subpage == LibraryConfig.SidebarPage.NONE || space.capacity() < 4) return virtualIndex < entries.size() ? entries.get(virtualIndex) : null;
        int first = space.capacity() / 2, second = space.capacity() - first;
        int cell = virtualIndex - grid.firstIndex();
        boolean sub = cell >= first;
        int index = grid.page() * (sub ? second : first) + cell - (sub ? first : 0);
        var sourceEntries = sub ? subentries : entries;
        return index < sourceEntries.size() ? sourceEntries.get(index) : null;
    }

    public static ItemStack hoveredItem(Screen screen, double x, double y) {
        var entry = entryAt(screen, x, y);
        return entry == null ? ItemStack.EMPTY : entry.stack();
    }

    public static List<Component> tooltip(Screen screen, double x, double y, ItemStack stack) {
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(Minecraft.getInstance(), stack));
        var entry = entryAt(screen, x, y);
        if (entry != null && entry.planned() != null) {
            var planned = entry.planned();
            if (planned.estimated()) lines.add(Component.translatable("screen.nexi.tree.chance_cost").withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("screen.nexi.plan.progress", planned.remaining(), planned.total()).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("screen.nexi.plan." + planned.state().name().toLowerCase(java.util.Locale.ROOT))
                    .withStyle(planned.state() == nexi.core.recipe.CraftingPlanEntries.State.ALL_INPUTS ? ChatFormatting.GREEN : ChatFormatting.GRAY));
            if (planned.recipe().isPresent()) {
                lines.add(Component.translatable("screen.nexi.plan.batches", planned.batches()).withStyle(ChatFormatting.GRAY));
                lines.add(Component.translatable("screen.nexi.plan.ready_batches", planned.craftableBatches()).withStyle(ChatFormatting.GRAY));
            }
            lines.add(Component.translatable("screen.nexi.plan.temporary").withStyle(ChatFormatting.DARK_GRAY));
        }
        if (entry != null && entry.recipe() != null) {
            var recipe = recipeAt(screen, x, y);
            if (recipe != null && recipe.informational()) {
                lines.addAll(nexi.client.recipe.ProcessingTooltips.lines(recipe.processing()));
                if (recipe.kind() == RecipeView.Kind.FUEL) {
                    recipe.inputs().getFirst().returned().stream().flatMap(value -> value.stacks().stream()).forEach(value ->
                            lines.add(Component.translatable("screen.nexi.ingredient_returned", value.getCount(), value.getHoverName())
                                    .withStyle(ChatFormatting.GRAY)));
                }
                lines.add(Component.translatable("screen.nexi.processing_no_transfer").withStyle(ChatFormatting.GRAY));
            } else {
                lines.add(Component.translatable("screen.nexi.saved_fill_help").withStyle(ChatFormatting.GRAY));
                if (nexi.client.library.LibraryConfig.CRAFT_MOUSE_GESTURES.get()) {
                    lines.add(Component.translatable("transfer.nexi.craft_help").withStyle(ChatFormatting.GRAY));
                }
            }
        }
        if (entry != null && entry.recipe() != null && recipeAt(screen, x, y) == null) {
            lines.add(Component.translatable("screen.nexi.recipe_unavailable").withStyle(ChatFormatting.GRAY));
        }
        if (entry != null && entry.planned() == null) {
            lines.add(Component.translatable("screen.nexi.favorite_drag_help").withStyle(ChatFormatting.DARK_GRAY));
        }
        return lines;
    }

    public static @Nullable RecipeView recipeAt(Screen screen, double x, double y) {
        var entry = entryAt(screen, x, y);
        return entry == null || entry.recipe() == null ? null : RecipeCatalog.bookmark(entry.recipe(), entry.value());
    }

    public static @Nullable Component hintAt(Screen screen, double x, double y) {
        if (contains(screen, x, y) && y < layout.gridY()) {
            var hint = Component.translatable("screen.nexi.saved_header",
                    Component.translatable(sourceKey()),
                    grid.page() + 1, grid.pageCount()).append("\n").append(Component.translatable("screen.nexi.plan.clear_help"));
            if (source == 2) hint.append("\n").append(Component.translatable("screen.nexi.craftables_help"));
            if (source == 3) hint.append("\n").append(Component.translatable("screen.nexi.craft_history_help"));
            return hint;
        }
        return null;
    }

    public static boolean openItem(Screen screen, double x, double y, boolean uses, boolean replay) {
        var entry = entryAt(screen, x, y);
        return entry != null && RecipeOverlay.open(screen, entry.value(), uses || replay && entry.uses(),
                uses ? null : entry.recipe());
    }

    public static boolean replayUses() { return source == 1; }

    public static boolean ownsPress(Screen screen, int button) {
        return owner == screen && captured.contains(button);
    }

    public static boolean fillRecipeAt(Screen screen, MouseButtonEvent mouse) {
        var entry = entryAt(screen, mouse.x(), mouse.y());
        if (entry != null && entry.ingredient() != null) return false;
        var craft = nexi.core.recipe.CraftingGesture.mouse(mouse.button(), mouse.hasAltDown(), mouse.hasShiftDown(),
                mouse.hasControlDown(), nexi.client.library.LibraryConfig.CRAFT_MOUSE_GESTURES.get());
        if (craft != null && entry != null && entry.recipe() != null) {
            if (!RecipeOverlay.isOpen(screen)) captured.press(mouse.button());
            screen.setFocused(null);
            if (RecipeFiller.craftSaved(screen, entry.recipe(), entry.stack(), craft)) RecipeOverlay.dismiss(screen);
            return true;
        }
        var action = SavedRecipeAction.of(mouse.button(), mouse.hasShiftDown(), mouse.hasControlDown(),
                entry != null && entry.recipe() != null);
        if (action == SavedRecipeAction.LOOKUP) {
            return false;
        }
        // The modal already owns this press. Giving both layers a capture leaves one stale after the
        // release is consumed by the first owner, swallowing the next native inventory release.
        if (!RecipeOverlay.isOpen(screen)) {
            captured.press(mouse.button());
        }
        screen.setFocused(null);
        if (RecipeFiller.fillSaved(screen, entry.recipe(), entry.stack(), action.sets())) {
            RecipeOverlay.dismiss(screen);
        }
        return true;
    }

    public static boolean click(ScreenEvent.MouseButtonPressed.Pre event) {
        var mouse = event.getMouseButtonEvent();
        if (!contains(event.getScreen(), mouse.x(), mouse.y())) {
            return false;
        }
        captured.press(mouse.button());
        event.getScreen().setFocused(null);
        if (mouse.button() == 0 && space.isFree(previous()) && previous().contains(mouse.x(), mouse.y())) {
            turn(-1);
        } else if (mouse.button() == 0 && space.isFree(next()) && next().contains(mouse.x(), mouse.y())) {
            turn(1);
        } else if (mouse.button() == 0 && space.isFree(header()) && header().contains(mouse.x(), mouse.y())) {
            source = (source + 1) % 5;
            SavedItems.sidebarSource(source);
            if (source != 2) Craftables.close(event.getScreen());
            page = 0;
            revision = -1;
            refresh(event.getScreen());
        } else if (mouse.button() == 1 && space.isFree(header()) && header().contains(mouse.x(), mouse.y())) {
            CraftingPlan.clear();
            refresh(event.getScreen());
        } else if (fillRecipeAt(event.getScreen(), mouse)) {
            // Modified saved-recipe clicks fill directly and keep their release owned by the sidebar.
        } else if (mouse.button() == 0 || mouse.button() == 1) {
            openItem(event.getScreen(), mouse.x(), mouse.y(), mouse.button() == 1, true);
        }
        event.setCanceled(true);
        return true;
    }

    public static boolean release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (owner == event.getScreen() && captured.release(event.getButton())) {
            event.setCanceled(true);
            return true;
        }
        return false;
    }

    public static boolean drag(ScreenEvent.MouseDragged.Pre event) {
        if (ownsPress(event.getScreen(), event.getMouseButton())) {
            event.setCanceled(true);
            return true;
        }
        return false;
    }

    public static boolean scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (!contains(event.getScreen(), event.getMouseX(), event.getMouseY())) {
            return false;
        }
        if (event.getScrollDeltaY() != 0) {
            turn(event.getScrollDeltaY() > 0 ? -1 : 1);
        }
        event.setCanceled(true);
        return true;
    }

    private static void turn(int delta) {
        page = Math.floorMod(page + delta, grid.pageCount());
    }

    private static Bounds previous() { return new Bounds(layout.x(), layout.y(), layout.header() ? 12 : 0, layout.header() ? 12 : 0); }
    private static Bounds next() { return new Bounds(layout.x() + layout.width() - 12, layout.y(), layout.header() ? 12 : 0, layout.header() ? 12 : 0); }
    private static Bounds header() { return new Bounds(layout.x() + 14, layout.y(), layout.header() ? Math.max(0, layout.width() - 28) : 0, layout.header() ? 14 : 0); }

    public static void render(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        refresh(screen);
        if (owner != screen || space == null) {
            return;
        }
        var font = Minecraft.getInstance().font;
        graphics.nextStratum();
        if (LibraryConfig.SIDEBAR_THEME.get() == LibraryConfig.Theme.VANILLA) {
            for (int cell = 0; cell < space.capacity(); cell++) {
                int physical = space.physicalCell(cell);
                EmiGui.widget(graphics, layout.gridX() + physical % layout.columns() * 18,
                        layout.gridY() + physical / layout.columns() * 18, 0, 0, 18, 18);
            }
        }
        Component name = Component.translatable(sourceKey());
        if (subpage != LibraryConfig.SidebarPage.NONE) name = name.copy().append(" + ").append(Component.translatable(pageKey(subpage)));
        String heading = name.getString() + (source == 2 && Craftables.scanning() ? "… " : " ") + (grid.page() + 1) + "/" + grid.pageCount();
        if (layout.header() && space.isFree(header())) {
            var icon = (switch (source) { case 1 -> net.minecraft.world.item.Items.CLOCK; case 2 -> net.minecraft.world.item.Items.CRAFTING_TABLE;
                case 3 -> net.minecraft.world.item.Items.WRITABLE_BOOK; case 4 -> net.minecraft.world.item.Items.COMPASS;
                default -> net.minecraft.world.item.Items.NETHER_STAR; }).getDefaultInstance();
            graphics.pose().pushMatrix();
            try { graphics.pose().translate(layout.x() + 14, layout.y()); graphics.pose().scale(.75f, .75f); graphics.item(icon, 0, 0); }
            finally { graphics.pose().popMatrix(); }
            graphics.centeredText(font, font.plainSubstrByWidth(heading, Math.max(0, layout.width() - 42)),
                    layout.x() + layout.width() / 2 + 6, layout.y() + 2, 0xFFFFFFFF);
        }
        if (layout.header() && space.isFree(previous())) {
            EmiGui.arrow(graphics, previous(), true, grid.pageCount() > 1, mouseX, mouseY);
        }
        if (layout.header() && space.isFree(next())) {
            EmiGui.arrow(graphics, next(), false, grid.pageCount() > 1, mouseX, mouseY);
        }
        for (int index = grid.firstIndex(); index < grid.endIndex(); index++) {
            int tile = space.physicalCell(index - grid.firstIndex());
            int x = layout.gridX() + tile % layout.columns() * 18;
            int y = layout.gridY() + tile / layout.columns() * 18;
            var entry = displayAt(index);
            if (entry == null) continue;
            ItemStack stack = entry.stack();
            RecipeView recipe = entry.recipe() == null ? null : RecipeCatalog.bookmark(entry.recipe(), entry.value());
            if (recipe != null) {
                int count = recipe.outputs().stream().flatMap(output -> output.stacks().stream()).filter(result -> ItemStack.isSameItemSameComponents(result, entry.stack()))
                        .mapToInt(ItemStack::getCount).findFirst().orElse(1);
                stack = stack.copyWithCount(count);
            }
            if (entry.ingredient() != null) nexi.client.ingredient.Ingredients.render(graphics, entry.value(), x + 1, y + 1, 16, 16, System.currentTimeMillis() / 1000);
            else nexi.client.ingredient.SafeItems.draw(graphics, stack, x + 1, y + 1, false);
            if (entry.planned() == null && entry.ingredient() == null) graphics.itemDecorations(font, stack, x + 1, y + 1);
            if (new Bounds(x, y, 18, 18).contains(mouseX, mouseY)) {
                graphics.fill(x, y, x + 18, y + 18, 0x60FFFFFF);
            }
        }
        // Retained GUI item models can cover sprites submitted in the same stratum. EMI raises its marker
        // above the model; put every recipe badge in a later stratum, including unresolved recipe pins.
        graphics.nextStratum();
        if (subpage != LibraryConfig.SidebarPage.NONE && space.capacity() >= 4) {
            int split = space.physicalCell(space.capacity() / 2);
            int x = layout.gridX() + split % layout.columns() * 18;
            int y = layout.gridY() + split / layout.columns() * 18;
            graphics.fill(x, y, layout.gridX() + layout.columns() * 18, y + 1, 0xFF88BBFF);
        }
        for (int index = grid.firstIndex(); index < grid.endIndex(); index++) {
            var entry = displayAt(index);
            if (entry == null) continue;
            int tile = space.physicalCell(index - grid.firstIndex());
            int x = layout.gridX() + tile % layout.columns() * 18;
            int y = layout.gridY() + tile / layout.columns() * 18;
            if (entry.recipe() != null) EmiGui.recipeFavorite(graphics, x + 1, y + 1);
            if (entry.planned() != null) {
                int color = switch (entry.planned().state()) {
                    case ALL_INPUTS -> 0xFF55EE88;
                    case SOME_INPUTS -> 0xFFFFCC55;
                    case MISSING -> 0xFF88BBFF;
                    case UNRESOLVED -> 0xFFFF6666;
                };
                graphics.fill(x, y, x + 2, y + 18, color);
                String amount = (entry.planned().estimated() ? "≈" : "") + planAmount(entry.planned().remaining());
                nexi.client.recipe.MicroAmounts.draw(graphics, amount, x + 18, y + 18, 16);
            }
        }
        if (!RecipeOverlay.isOpen(screen)) {
            // Item tooltips, including the rendered recipe, share RecipeOverlay's post-screen pass.
            if (contains(screen, mouseX, mouseY) && mouseY < layout.gridY()) {
                var hint = hintAt(screen, mouseX, mouseY);
                if (hint != null) graphics.setTooltipForNextFrame(nexi.client.TooltipLines.wrap(hint, screen.width), mouseX, mouseY);
            }
        }
    }

    private static String planAmount(long amount) {
        if (amount < 1_000) return Long.toString(amount);
        if (amount < 1_000_000) return amount / 1_000 + "k";
        if (amount < 1_000_000_000) return amount / 1_000_000 + "M";
        return "1G+";
    }

    private static String sourceKey() {
        return source == 4 ? "screen.nexi.index" : source == 3 ? "screen.nexi.craft_history"
                : source == 2 ? "screen.nexi.craftables" : source == 1 ? "screen.nexi.recent" : "screen.nexi.favorites";
    }
    private static String pageKey(LibraryConfig.SidebarPage page) { return switch (page) {
        case INDEX -> "screen.nexi.index"; case FAVORITES -> "screen.nexi.favorites";
        case LOOKUP_HISTORY -> "screen.nexi.recent"; case CRAFTABLES -> "screen.nexi.craftables";
        case CRAFT_HISTORY -> "screen.nexi.craft_history"; default -> "screen.nexi.no_results";
    }; }

    public static boolean favoritesAt(Screen screen, double x, double y) {
        if (!contains(screen, x, y) || y < layout.gridY()) return false;
        int index = space.itemAt(grid, x, y);
        return secondPanel(index) ? subpage == LibraryConfig.SidebarPage.FAVORITES : source == 0;
    }

    public static boolean persistentAt(Screen screen, double x, double y) {
        var entry = entryAt(screen, x, y);
        return favoritesAt(screen, x, y) && entry != null && entry.planned() == null;
    }

    public static void renderInsertion(Screen screen, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        if (!favoritesAt(screen, mouseX, mouseY)) return;
        int index = space.itemAt(grid, mouseX, mouseY);
        if (index < 0) return;
        int tile = space.physicalCell(index - grid.firstIndex());
        int x = layout.gridX() + tile % layout.columns() * 18;
        int y = layout.gridY() + tile / layout.columns() * 18;
        graphics.fill(x, y, x + 2, y + 18, 0xFF55EE88);
    }

    public static void showFavorites(Screen screen) {
        source = 0;
        SavedItems.sidebarSource(source);
        Craftables.close(screen);
        page = 0;
        revision = -1;
        refresh(screen);
    }
}
