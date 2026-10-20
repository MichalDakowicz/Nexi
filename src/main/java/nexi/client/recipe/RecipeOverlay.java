package nexi.client.recipe;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackLinkedSet;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.RenderTooltipEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import nexi.Nexi;
import nexi.client.overlay.InventorySidebar;
import nexi.client.compat.WorkspaceScreens;
import nexi.client.overlay.SavedSidebar;
import nexi.client.overlay.FavoriteDrag;
import nexi.client.library.SavedItems;
import nexi.client.recipe.RecipeView.Ingredient;
import nexi.client.recipe.RecipeView.Kind;
import nexi.client.recipe.RecipeRenderer.Tile;
import nexi.client.screen.ItemBrowserScreen;
import nexi.core.grid.SidebarLayout.Bounds;
import nexi.core.recipe.CapturedButtons;
import nexi.core.recipe.MaterialPlan;
import nexi.core.recipe.LookupHistory;
import nexi.core.recipe.RecipePageLayout;
import nexi.core.recipe.SavedRecipeAction;
import nexi.core.recipe.CraftingGesture;
import nexi.core.recipe.CraftingTakePlan.Destination;
import nexi.client.library.LibraryConfig;
import nexi.client.library.SavedRecipeDefaults;
import nexi.client.ingredient.Ingredients;
import nexi.core.ingredient.IngredientValue;
import net.minecraft.client.input.MouseButtonEvent;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * Recipe navigation stays on the existing screen. Replacing an AbstractContainerScreen calls removed(),
 * which can close its menu and dispose of a crafting grid; a modal preserves the real container lifecycle.
 */
public final class RecipeOverlay {
    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(Nexi.id("main"));
    private static final KeyMapping RECIPES = new KeyMapping("key.nexi.recipes", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, InputConstants.KEY_R, CATEGORY);
    private static final KeyMapping USES = new KeyMapping("key.nexi.uses", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, InputConstants.KEY_U, CATEGORY);
    private static final KeyMapping FAVORITE = new KeyMapping("key.nexi.favorite", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, InputConstants.KEY_A, CATEGORY);
    private static final KeyMapping ALL_RECIPES = new KeyMapping("key.nexi.all_recipes", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
    private static final KeyMapping TREE = new KeyMapping("key.nexi.recipe_tree", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
    private static final KeyMapping DEFAULT = new KeyMapping("key.nexi.recipe_default", KeyConflictContext.GUI,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
    private static final KeyMapping[] CRAFT = {craftKey("craft_one"), craftKey("craft_all"),
            craftKey("craft_cursor_one"), craftKey("craft_cursor_all")};
    private static final String[] ACTION_NAMES = {"toggle_overlay", "config", "back", "forward", "hide", "copy_id", "create_cursor", "create_inventory", "delete_cursor", "recipe_screenshot"};
    private static final KeyMapping[] ACTIONS = java.util.Arrays.stream(ACTION_NAMES).map(RecipeOverlay::craftKey).toArray(KeyMapping[]::new);
    private static final java.util.Set<Integer> actionPressed = new java.util.HashSet<>();
    private static int favoritePressed = -1;
    private static int craftPressed = -1;
    private static int defaultPressed = -1;
    private static final CapturedButtons captured = new CapturedButtons();
    private static @Nullable Session session;
    private static @Nullable Screen captureOwner;
    private static boolean drawingTooltip;

    private RecipeOverlay() {}
    public static void clearWorld() {
        RecipeScreenshots.clear();
        session = null; captureOwner = null; captured.clear(); actionPressed.clear();
        favoritePressed = craftPressed = defaultPressed = -1;
        InventorySidebar.clear(); FavoriteDrag.clear(); nexi.client.screen.SettingsOverlay.clear();
        CraftingPlan.clear(); Craftables.clear();
    }

    private static KeyMapping craftKey(String name) {
        return new KeyMapping("key.nexi." + name, KeyConflictContext.GUI,
                InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, CATEGORY);
    }

    private static CraftingGesture craftAction(int index) {
        return new CraftingGesture(index < 2 ? Destination.INVENTORY : Destination.CURSOR, index % 2 == 1);
    }

    public static void register(IEventBus modBus) {
        RecipeScreenshots.register();
        modBus.addListener(RecipeOverlay::keys);
        var bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGHEST, RecipeOverlay::key);
        bus.addListener(EventPriority.HIGHEST, RecipeOverlay::click);
        bus.addListener(RecipeOverlay::browserClick);
        bus.addListener(EventPriority.HIGHEST, RecipeOverlay::release);
        bus.addListener(EventPriority.HIGHEST, RecipeOverlay::drag);
        bus.addListener(EventPriority.HIGHEST, RecipeOverlay::scroll);
        bus.addListener(EventPriority.HIGHEST, RecipeOverlay::character);
        bus.addListener(EventPriority.HIGHEST, RecipeOverlay::keyRelease);
        bus.addListener(EventPriority.HIGHEST, RecipeOverlay::render);
        bus.addListener(EventPriority.LOWEST, RecipeOverlay::drawTooltip);
        bus.addListener(RecipeOverlay::tooltip);
        bus.addListener(RecipeOverlay::close);
        bus.addListener(RecipeOverlay::logout);
    }

    private static void keys(RegisterKeyMappingsEvent event) {
        event.register(RECIPES);
        event.register(USES);
        event.register(FAVORITE);
        event.register(ALL_RECIPES);
        event.register(TREE);
        event.register(DEFAULT);
        for (var binding : CRAFT) event.register(binding);
        for (var binding : ACTIONS) event.register(binding);
    }

    public static boolean isOpen(Screen screen) {
        return session != null && session.owner == screen;
    }

    public static void dismiss(Screen screen) {
        if (isOpen(screen)) {
            session = null;
        }
    }

    public static @Nullable Bounds bounds(Screen screen) {
        if (!isOpen(screen)) {
            return null;
        }
        session.layout();
        return session.panelBounds();
    }

    public static List<Bounds> navigationBounds(Screen screen) {
        if (!isOpen(screen)) return List.of();
        session.layout();
        if (session.tree != null) return List.of(session.tree.back());
        var bounds = new ArrayList<Bounds>();
        bounds.add(session.layout.back());
        bounds.add(session.layout.forward());
        for (var placement : session.placed) {
            bounds.add(placement.defaultButton());
            bounds.add(placement.treeButton());
            bounds.add(placement.fillButton());
            bounds.add(placement.screenshotButton());
        }
        return List.copyOf(bounds);
    }

    public static boolean open(Screen screen, ItemStack stack, boolean uses) {
        return open(screen, stack, uses, null);
    }

    public static boolean open(Screen screen, @Nullable IngredientValue value, boolean uses) {
        return open(screen, value, uses, null);
    }

    public static boolean open(Screen screen, @Nullable IngredientValue value, boolean uses, @Nullable String recipe) {
        if (!Ingredients.available(value)) return false;
        if (value.type().equals(IngredientValue.ITEM)) return open(screen, Ingredients.asItem(value), uses, recipe);
        if (Minecraft.getInstance().level == null || screen instanceof AbstractContainerScreen<?> container
                && !container.getMenu().getCarried().isEmpty()) return false;
        if (!isOpen(screen)) session = new Session(screen);
        else session.history.push(session.navigation());
        screen.setFocused(null);
        session.tree = null;
        var bookmarked = recipe == null ? null : RecipeCatalog.bookmark(recipe, value);
        session.current = new Lookup(ItemStack.EMPTY, uses || bookmarked != null && bookmarked.result().empty(), null, 0, value);
        session.filter();
        boolean focused = recipe != null && !uses && session.focusRecipe(recipe);
        SavedItems.remember(value, uses, focused ? recipe : null);
        return true;
    }

    public static boolean open(Screen screen, ItemStack stack, boolean uses, @Nullable String recipe) {
        if (stack.isEmpty() || Minecraft.getInstance().level == null
                || screen instanceof AbstractContainerScreen<?> container && !container.getMenu().getCarried().isEmpty()) {
            return false;
        }
        if (!isOpen(screen)) {
            session = new Session(screen);
        } else {
            session.history.push(session.navigation());
        }
        screen.setFocused(null);
        session.tree = null;
        var bookmarked = recipe == null ? null : RecipeCatalog.bookmark(recipe, stack);
        session.current = new Lookup(stack.copy(), uses || bookmarked != null && bookmarked.result().stacks().isEmpty(), null, 0);
        session.filter();
        boolean focused = recipe != null && !uses && session.focusRecipe(recipe);
        SavedItems.remember(stack, uses, focused ? recipe : null);
        return true;
    }

    public static boolean openAll(Screen screen) {
        return openAll(screen, isOpen(screen) ? session.current.category() : null);
    }

    public static boolean showTree(Screen screen, ItemStack output, @Nullable String recipeId) {
        RecipeView recipe = recipeId == null ? RecipeCatalog.build().find(output, false).stream()
                .filter(RecipeView::supportsTree).findFirst().orElse(null) : RecipeCatalog.bookmark(recipeId, output);
        if (recipe == null || !recipe.supportsTree() || !open(screen, output, false, recipe.id())) return false;
        var requestedOutput = output;
        if (recipe.result().stacks().stream().noneMatch(stack -> ItemStack.isSameItemSameComponents(stack, requestedOutput))) output = recipe.result().at(0);
        session.beginTree(recipe, output.copy(), recipeId == null);
        return true;
    }

    private static boolean openAll(Screen screen, @Nullable String category) {
        if (Minecraft.getInstance().level == null || !(screen instanceof AbstractContainerScreen<?>
                || screen instanceof ItemBrowserScreen) || screen instanceof AbstractContainerScreen<?> container
                && !container.getMenu().getCarried().isEmpty()) return false;
        if (!isOpen(screen)) {
            session = new Session(screen);
        } else {
            session.history.push(session.navigation());
        }
        screen.setFocused(null);
        session.tree = null;
        session.current = new Lookup(ItemStack.EMPTY, false, category, 0);
        session.filter();
        // All/category lookup is navigation, not a lookup of an item. Do not serialize an empty MRU pin.
        return true;
    }

    public static void capture(Screen screen, int button) {
        captureOwner = screen;
        captured.press(button);
    }

    private static void close(ScreenEvent.Closing event) {
        actionPressed.clear();
        favoritePressed = -1;
        craftPressed = -1;
        defaultPressed = -1;
        if (isOpen(event.getScreen())) {
            session = null;
        }
        if (captureOwner == event.getScreen()) {
            captureOwner = null;
            captured.clear();
        }
    }

    private static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        CraftingPlan.clear();
        Craftables.clear();
        // History can now own whole tree models. Drop it explicitly even if a custom host skips its
        // ordinary screen-closing notification, so no registry-dependent choices survive another world.
        session = null;
        captureOwner = null;
        captured.clear();
        favoritePressed = -1;
        craftPressed = -1;
        defaultPressed = -1;
    }

    private static boolean textFocused(GuiEventListener listener, int depth) {
        if (listener instanceof EditBox box && box.isFocused()) {
            return true;
        }
        return depth > 0 && listener instanceof ContainerEventHandler parent && parent.getFocused() != null
                && textFocused(parent.getFocused(), depth - 1);
    }

    private static ItemStack hovered(Screen screen, double x, double y) {
        if (isOpen(screen)) {
            ItemStack tile = session.itemAt(x, y);
            return tile.isEmpty() && !session.ownsPoint(x, y)
                    ? InventorySidebar.hoveredItem(screen, x, y) : tile;
        }
        ItemStack sidebar = InventorySidebar.hoveredItem(screen, x, y);
        if (!sidebar.isEmpty()) {
            return sidebar;
        }
        if (screen instanceof ItemBrowserScreen browser) {
            return browser.hoveredItem(x, y);
        }
        ItemStack virtual = WorkspaceScreens.hovered(screen, x, y);
        if (!virtual.isEmpty()) {
            return virtual;
        }
        if (screen instanceof AbstractContainerScreen<?> container) {
            var slot = container.getHoveredSlot();
            return slot != null && slot.isActive() && new Bounds(container.getLeftPos() + slot.x - 1,
                    container.getTopPos() + slot.y - 1, 18, 18).contains(x, y) ? slot.getItem() : ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    public static @Nullable IngredientValue hoveredValue(Screen screen, double x, double y) {
        if (isOpen(screen)) {
            var tile = session.tileAt(x, y);
            if (tile != null) return tile.ingredient().valueAt(session.cycle());
            if (session.ownsPoint(x, y) && session.tree == null) return null;
        }
        var sidebar = InventorySidebar.hoveredValue(screen, x, y);
        if (sidebar != null) return sidebar;
        if (!isOpen(screen) && screen instanceof ItemBrowserScreen browser) return browser.hoveredValue(x, y);
        if (!isOpen(screen)) {
            var virtual = nexi.client.integration.NexiPlugins.hoveredIngredient(screen, x, y);
            if (virtual != null) return virtual;
        }
        var item = hovered(screen, x, y);
        return item.isEmpty() ? null : Ingredients.item(item);
    }

    private static SavedItems.@Nullable Display savedAt(Screen screen, double x, double y) {
        var left = SavedSidebar.entryAt(screen, x, y);
        return left == null ? InventorySidebar.savedEntryAt(screen, x, y) : left;
    }
    private static @Nullable RecipeView savedRecipeAt(Screen screen, double x, double y) {
        var entry = savedAt(screen, x, y);
        return entry == null || entry.recipe() == null ? null : RecipeCatalog.bookmark(entry.recipe(), entry.value());
    }

    private static void key(ScreenEvent.KeyPressed.Pre event) {
        Screen screen = event.getScreen();
        if (FavoriteDrag.active(screen)) {
            FavoriteDrag.cancel(screen);
            if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE) {
                event.setCanceled(true);
                return;
            }
        }
        var client = Minecraft.getInstance();
        double x = client.mouseHandler.getScaledXPos(client.getWindow());
        double y = client.mouseHandler.getScaledYPos(client.getWindow());
        boolean typing = InventorySidebar.searchFocused(screen) || textFocused(screen, 16)
                || WorkspaceScreens.textFocused(screen);
        if (!typing) {
            if (actionPressed.contains(event.getKeyCode())) { event.setCanceled(true); return; }
            for (int index = 0; index < ACTIONS.length; index++) if (ACTIONS[index].matches(event.getKeyEvent())
                    && action(screen, index, x, y, event.getKeyEvent().hasShiftDown(), event.getKeyEvent().hasControlDown())) {
                actionPressed.add(event.getKeyCode()); event.setCanceled(true); return;
            }
        }
        if (DEFAULT.matches(event.getKeyEvent())) {
            if (typing) return;
            if (defaultPressed == event.getKeyCode() || defaultAt(screen, x, y, event.getKeyEvent().hasShiftDown())) {
                defaultPressed = event.getKeyCode();
                event.setCanceled(true);
                return;
            }
        }
        for (int index = 0; index < CRAFT.length; index++) {
            if (CRAFT[index].matches(event.getKeyEvent())) {
                if (typing) return;
                if (craftPressed == event.getKeyCode() || craftAt(screen, x, y, craftAction(index))) {
                    craftPressed = event.getKeyCode();
                    event.setCanceled(true);
                    return;
                }
            }
        }
        // Search fields can own keyboard focus inside Core wrappers that are not vanilla EditBoxes.
        // Leave these key presses to text dispatch before either modal or global shortcuts see them.
        if (typing && (RECIPES.matches(event.getKeyEvent()) || USES.matches(event.getKeyEvent())
                || FAVORITE.matches(event.getKeyEvent()) || ALL_RECIPES.matches(event.getKeyEvent())
                || TREE.matches(event.getKeyEvent()))) return;
        if (!typing && TREE.matches(event.getKeyEvent()) && openTree(screen, x, y)) {
            event.setCanceled(true);
            return;
        }
        if (!typing && ALL_RECIPES.matches(event.getKeyEvent()) && openAll(screen)) {
            event.setCanceled(true);
            return;
        }
        if (FAVORITE.matches(event.getKeyEvent()) && !typing
                && (favoritePressed == event.getKeyCode() || favoriteAt(screen, x, y))) {
            favoritePressed = event.getKeyCode(); event.setCanceled(true); return;
        }
        if (isOpen(screen)) {
            if (InventorySidebar.searchFocused(screen)) {
                return;
            }
            if (event.getKeyEvent().hasAltDown() && event.getKeyCode() == GLFW.GLFW_KEY_RIGHT) {
                session.forward();
            } else if (event.getKeyEvent().hasAltDown() && event.getKeyCode() == GLFW.GLFW_KEY_LEFT) {
                session.back();
            } else if (event.getKeyCode() == GLFW.GLFW_KEY_ESCAPE || event.getKeyCode() == GLFW.GLFW_KEY_BACKSPACE) {
                if (session.tree == null || !session.tree.closeChoices()) session.back();
            } else if (RECIPES.matches(event.getKeyEvent()) || USES.matches(event.getKeyEvent())) {
                openHovered(screen, x, y, USES.matches(event.getKeyEvent()), false);
            } else if (session.tree != null) {
                long step = event.getKeyEvent().hasShiftDown() ? 64 : 1;
                if (event.getKeyCode() == GLFW.GLFW_KEY_EQUAL || event.getKeyCode() == GLFW.GLFW_KEY_KP_ADD) session.tree.adjust(step);
                else if (event.getKeyCode() == GLFW.GLFW_KEY_MINUS || event.getKeyCode() == GLFW.GLFW_KEY_KP_SUBTRACT) session.tree.adjust(-step);
            } else if (event.getKeyCode() == GLFW.GLFW_KEY_LEFT || event.getKeyCode() == GLFW.GLFW_KEY_PAGE_UP) {
                session.page(-1);
            } else if (event.getKeyCode() == GLFW.GLFW_KEY_RIGHT || event.getKeyCode() == GLFW.GLFW_KEY_PAGE_DOWN) {
                session.page(1);
            } else if (event.getKeyCode() == GLFW.GLFW_KEY_TAB) {
                session.category(event.getKeyEvent().hasShiftDown() ? -1 : 1);
            }
            event.setCanceled(true);
        } else if (!typing
                && (RECIPES.matches(event.getKeyEvent()) || USES.matches(event.getKeyEvent()))
                && openHovered(screen, x, y, USES.matches(event.getKeyEvent()), false)) {
            event.setCanceled(true);
        }
    }

    private static boolean openHovered(Screen screen, double x, double y, boolean uses, boolean replay) {
        return SavedSidebar.openItem(screen, x, y, uses, replay) || open(screen, hoveredValue(screen, x, y), uses);
    }

    private static boolean favoriteAt(Screen screen, double x, double y) {
        var recipe = isOpen(screen) ? session.favoriteRecipeAt(x, y) : null;
        var value = recipe == null ? hoveredValue(screen, x, y) : recipe.favoriteValue(session.cycle());
        if (recipe != null) { var tile = session.tileAt(x, y); if (tile != null && tile.recipe() != null) value = tile.ingredient().valueAt(session.cycle()); }
        if (value == null) return false;
        var saved = savedAt(screen, x, y);
        if (saved != null && saved.planned() != null) SavedItems.addFavorite(value, saved.recipe());
        else SavedItems.toggle(value, recipe != null ? recipe.id() : saved == null ? null : saved.recipe());
        return true;
    }

    private static boolean action(Screen screen, int index, double x, double y, boolean shift, boolean control) {
        if (index == 0) { LibraryConfig.OVERLAY_VISIBLE.set(!LibraryConfig.OVERLAY_VISIBLE.get()); LibraryConfig.SPEC.save(); return true; }
        if (index == 1) { nexi.client.screen.SettingsOverlay.open(screen); return true; }
        if (index == 2 || index == 3) {
            if (!isOpen(screen)) return false;
            if (index == 2) session.back(); else session.forward(); return true;
        }
        if (index == 8) return nexi.client.CheatControls.delete();
        if (index == 9) {
            if (!isOpen(screen) || session.tree != null) return false;
            for (var placement : session.placed) if (placement.bounds().contains(x, y)) return RecipeScreenshots.capture(
                    new Bounds(placement.bounds().x() - 4, placement.bounds().y() - 4, placement.bounds().width() + 8, placement.bounds().height() + 8));
            return false;
        }
        var value = hoveredValue(screen, x, y);
        if (index == 4) {
            if (!LibraryConfig.EDIT_MODE.get() || value == null) return false;
            SavedItems.enterScreen();
            if (!nexi.client.library.SavedHidden.hide(value, shift)) Minecraft.getInstance().player.sendOverlayMessage(Component.translatable("screen.nexi.hidden_failed"));
            return true;
        }
        if (index == 5) {
            var recipe = isOpen(screen) ? session.favoriteRecipeAt(x, y) : savedRecipeAt(screen, x, y);
            String text = recipe == null ? value == null ? null : Ingredients.describe(value).id() : recipe.id();
            if (text == null) return false;
            Minecraft.getInstance().keyboardHandler.setClipboard(text);
            Minecraft.getInstance().player.sendOverlayMessage(Component.translatable("screen.nexi.copied_id", text)); return true;
        }
        return value != null && nexi.client.CheatControls.act(value, index == 7, control);
    }

    private static boolean craftAt(Screen screen, double x, double y, CraftingGesture action) {
        var entry = savedAt(screen, x, y);
        if (entry != null && entry.recipe() != null) {
            if (RecipeFiller.craftSaved(screen, entry.recipe(), entry.stack(), action)) dismiss(screen);
            return true;
        }
        if (isOpen(screen) && session.tree == null) {
            session.layout();
            for (var placement : session.placed) {
                if (placement.bounds().contains(x, y) || placement.fillButton().contains(x, y)) {
                    if (RecipeFiller.craft(screen, placement.recipe(), session.cycle(), action)) dismiss(screen);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean openTree(Screen screen, double x, double y) {
        RecipeView recipe = isOpen(screen) ? session.favoriteRecipeAt(x, y) : null;
        if (recipe == null) recipe = savedRecipeAt(screen, x, y);
        boolean useDefaultRoot = recipe == null;
        ItemStack hoveredOutput = ItemStack.EMPTY;
        if (recipe == null) {
            ItemStack item = hovered(screen, x, y);
            if (item.isEmpty()) return false;
            hoveredOutput = item;
            var catalog = isOpen(screen) ? session.catalog : RecipeCatalog.build();
            recipe = catalog.find(item, false).stream().filter(RecipeView::supportsTree).findFirst().orElse(null);
        }
        if (recipe == null || !recipe.supportsTree()) return false;
        ItemStack output = recipe.result().at(System.currentTimeMillis() / 1000);
        if (useDefaultRoot) {
            for (ItemStack alternative : recipe.result().stacks()) {
                if (ItemStack.isSameItemSameComponents(alternative, hoveredOutput)) { output = alternative; break; }
            }
        }
        if (!open(screen, output, false, recipe.id())) return false;
        session.beginTree(recipe, output, useDefaultRoot);
        return true;
    }

    private static boolean defaultAt(Screen screen, double x, double y, boolean clear) {
        if (isOpen(screen) && session.tree != null) return session.tree.toggleDefaultAt(x, y, clear);
        var saved = savedAt(screen, x, y);
        if (saved != null && saved.recipe() != null) {
            if (saved.recipe().startsWith("nexi-generated/")) return true;
            var recipe = RecipeCatalog.bookmark(saved.recipe(), saved.stack());
            if (recipe != null && recipe.informational()) return true;
            if (clear) SavedRecipeDefaults.clear(saved.stack());
            else if (RecipeCatalog.transferRecipe(saved.recipe()) != null
                    && RecipeCatalog.bookmark(saved.recipe(), saved.stack()) != null) {
                SavedRecipeDefaults.toggle(saved.stack(), saved.recipe());
            }
            return true;
        }
        if (isOpen(screen)) {
            session.layout();
            for (var placement : session.placed) {
                if (placement.bounds().contains(x, y) || placement.defaultButton().contains(x, y)) {
                    session.toggleDefault(placement, clear);
                    return true;
                }
            }
        }
        ItemStack item = hovered(screen, x, y);
        return clear && !item.isEmpty() && SavedRecipeDefaults.clear(item);
    }

    private static void browserClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (isOpen(event.getScreen())) {
            return;
        }
        var mouse = event.getMouseButtonEvent();
        if (event.getScreen() instanceof ItemBrowserScreen browser && (mouse.button() == 0 || mouse.button() == 1)
                && open(browser, browser.hoveredValue(mouse.x(), mouse.y()), mouse.button() == 1)) {
            capture(browser, mouse.button());
            event.setCanceled(true);
        }
    }

    private static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        Screen screen = event.getScreen();
        if (FavoriteDrag.active(screen)) {
            FavoriteDrag.cancel(screen);
            if (event.getMouseButtonEvent().button() != 0) capture(screen, event.getMouseButtonEvent().button());
            event.setCanceled(true);
            return;
        }
        var bindingMouse = event.getMouseButtonEvent();
        if (!InventorySidebar.searchFocused(screen) && !textFocused(screen, 16) && !WorkspaceScreens.textFocused(screen)) {
            if (RECIPES.matchesMouse(bindingMouse) && openHovered(screen, bindingMouse.x(), bindingMouse.y(), false, false)
                    || USES.matchesMouse(bindingMouse) && openHovered(screen, bindingMouse.x(), bindingMouse.y(), true, false)
                    || FAVORITE.matchesMouse(bindingMouse) && favoriteAt(screen, bindingMouse.x(), bindingMouse.y())
                    || ALL_RECIPES.matchesMouse(bindingMouse) && openAll(screen)
                    || TREE.matchesMouse(bindingMouse) && openTree(screen, bindingMouse.x(), bindingMouse.y())) {
                capture(screen, bindingMouse.button()); event.setCanceled(true); return;
            }
            for (int index = 0; index < ACTIONS.length; index++) if (ACTIONS[index].matchesMouse(bindingMouse)
                    && action(screen, index, bindingMouse.x(), bindingMouse.y(), bindingMouse.hasShiftDown(), bindingMouse.hasControlDown())) {
                capture(screen, bindingMouse.button()); event.setCanceled(true); return;
            }
            if (DEFAULT.matchesMouse(bindingMouse)
                    && defaultAt(screen, bindingMouse.x(), bindingMouse.y(), bindingMouse.hasShiftDown())) {
                capture(screen, bindingMouse.button());
                event.setCanceled(true);
                return;
            }
            for (int index = 0; index < CRAFT.length; index++) {
                if (CRAFT[index].matchesMouse(bindingMouse)
                        && craftAt(screen, bindingMouse.x(), bindingMouse.y(), craftAction(index))) {
                    capture(screen, bindingMouse.button());
                    event.setCanceled(true);
                    return;
                }
            }
        }
        var dragEntry = dragEntry(screen, bindingMouse.x(), bindingMouse.y());
        if (FavoriteDrag.press(event, dragEntry, () -> open(screen, dragEntry.value(), dragEntry.uses(), dragEntry.recipe()))) return;
        if (!isOpen(event.getScreen())) {
            return;
        }
        var mouse = event.getMouseButtonEvent();
        session.layout();
        if (!session.ownsPoint(mouse.x(), mouse.y()) && InventorySidebar.contains(event.getScreen(), mouse.x(), mouse.y())
                && InventorySidebar.hoveredValue(event.getScreen(), mouse.x(), mouse.y()) == null) {
            return;
        }
        capture(event.getScreen(), mouse.button());
        event.getScreen().setFocused(null);
        if (SavedSidebar.fillRecipeAt(event.getScreen(), mouse)) {
            // The same bookmark gesture works while the recipe modal is open, including safe release.
        } else if (mouse.button() == 3 || (session.tree != null ? session.tree.back() : session.layout.back()).contains(mouse.x(), mouse.y())) {
            session.back();
        } else if (mouse.button() == 4 || session.tree == null && mouse.button() == 0 && session.layout.forward().contains(mouse.x(), mouse.y())) {
            session.forward();
        } else if (session.tree != null) {
            var recipe = session.tree.openRecipeAt(mouse.x(), mouse.y());
            if (mouse.button() == 0 && recipe != null) open(event.getScreen(), session.tree.itemAt(mouse.x(), mouse.y()), false, recipe.id());
            else if (!session.tree.click(mouse, session.catalog) && (mouse.button() == 0 || mouse.button() == 1)) {
                openHovered(event.getScreen(), mouse.x(), mouse.y(), mouse.button() == 1, true);
            }
        } else if (mouse.button() == 0 && session.layout.previousPage().contains(mouse.x(), mouse.y())) {
            session.page(-1);
        } else if (mouse.button() == 0 && session.layout.nextPage().contains(mouse.x(), mouse.y())) {
            session.page(1);
        } else if (mouse.button() == 0 && session.layout.previousCategory().contains(mouse.x(), mouse.y())) {
            session.category(-1);
        } else if (mouse.button() == 0 && session.layout.nextCategory().contains(mouse.x(), mouse.y())) {
            session.category(1);
        } else if (mouse.button() == 0 && session.layout.categoryName().contains(mouse.x(), mouse.y())) {
            session.allInCategory();
        } else if (mouse.button() == 0 && session.categories.size() > session.layout.tabCapacity()
                && session.layout.previousTabs().contains(mouse.x(), mouse.y())) {
            session.tabPage(-1);
        } else if (mouse.button() == 0 && session.categories.size() > session.layout.tabCapacity()
                && session.layout.nextTabs().contains(mouse.x(), mouse.y())) {
            session.tabPage(1);
        } else if (mouse.button() == 0 && session.clickTab(mouse.x(), mouse.y())) {
            // Tab selection has already updated the shared drawing/input layout.
        } else if (mouse.button() == 1 && session.allInTab(mouse.x(), mouse.y())) {
            // EMI's category shortcut is a navigation step; preserve the item-filtered page for Back.
        } else if (mouse.button() == 0 && session.clickScreenshot(mouse.x(), mouse.y())) {
            // Native GPU readback captures the already displayed recipe frame.
        } else if (session.clickWidget(mouse)) {
            // Custom hit regions share recipe-local coordinates with rendering and tooltips.
        } else if ((mouse.button() == 0 || mouse.button() == 1) && session.clickDefault(mouse)) {
            // Preferences stay client-local; the existing menu and lookup history remain live.
        } else if (mouse.button() == 0 && session.clickTree(mouse.x(), mouse.y())) {
            // Tree is another history entry on this same host; Back restores the exact recipe page.
        } else if ((mouse.button() == 0 || mouse.button() == 1) && session.clickFill(mouse)) {
            // The press and its release stay captured after returning to the live container.
        } else if (mouse.button() == 0 || mouse.button() == 1) {
            openHovered(event.getScreen(), mouse.x(), mouse.y(), mouse.button() == 1, true);
        }
        event.setCanceled(true);
    }

    private static void release(ScreenEvent.MouseButtonReleased.Pre event) {
        if (FavoriteDrag.release(event)) return;
        if (InventorySidebar.ownsPress(event.getScreen(), event.getButton())) {
            return;
        }
        boolean owned = captureOwner == event.getScreen() && captured.release(event.getButton());
        if (isOpen(event.getScreen()) && session.tree != null) session.tree.release();
        if (isOpen(event.getScreen()) || owned) {
            event.setCanceled(true);
        }
    }

    private static void drag(ScreenEvent.MouseDragged.Pre event) {
        if (FavoriteDrag.drag(event)) return;
        if (InventorySidebar.ownsPress(event.getScreen(), event.getMouseButton())) {
            return;
        }
        if (isOpen(event.getScreen()) || captureOwner == event.getScreen() && captured.any()) {
            if (isOpen(event.getScreen()) && session.tree != null) session.tree.drag(event.getDragX(), event.getDragY());
            event.setCanceled(true);
        }
    }

    private static void scroll(ScreenEvent.MouseScrolled.Pre event) {
        if (isOpen(event.getScreen())) {
            if (!session.ownsPoint(event.getMouseX(), event.getMouseY())
                    && InventorySidebar.contains(event.getScreen(), event.getMouseX(), event.getMouseY())) {
                return;
            }
            if (event.getScrollDeltaY() != 0) {
                if (session.tree != null) session.tree.scroll(event.getScrollDeltaY(), event.getMouseX(), event.getMouseY());
                else if (!session.scrollStations(event.getMouseX(), event.getMouseY(), event.getScrollDeltaY() > 0 ? -1 : 1)) {
                    session.page(event.getScrollDeltaY() > 0 ? -1 : 1);
                }
            }
            event.setCanceled(true);
        }
    }

    private static void character(ScreenEvent.CharacterTyped.Pre event) {
        if (isOpen(event.getScreen()) && !InventorySidebar.searchFocused(event.getScreen())) {
            event.setCanceled(true);
        }
    }

    private static void keyRelease(ScreenEvent.KeyReleased.Pre event) {
        if (actionPressed.remove(event.getKeyCode())) event.setCanceled(true);
        if (defaultPressed == event.getKeyCode()) {
            defaultPressed = -1;
            event.setCanceled(true);
        }
        if (craftPressed == event.getKeyCode()) {
            craftPressed = -1;
            event.setCanceled(true);
        }
        if (favoritePressed == event.getKeyCode()) {
            favoritePressed = -1;
        }
        if (isOpen(event.getScreen())) {
            event.setCanceled(true);
        }
    }

    private static void tooltip(RenderTooltipEvent.Pre event) {
        if (RecipeScreenshots.cleanFrame()) { event.setCanceled(true); return; }
        // The saved grid also needs its own post pass: a queued native tooltip cannot append a client-only
        // recipe preview, and may otherwise win before the sidebar. Keep native item images and hooks below.
        Screen screen = Minecraft.getInstance().gui.screen();
        if (!drawingTooltip && screen != null
                && (isOpen(screen) || savedAt(screen, event.getX(), event.getY()) != null)) {
            event.setCanceled(true);
        }
    }

    private static void drawTooltip(ScreenEvent.Render.Post event) {
        if (RecipeScreenshots.cleanFrame()) return;
        if (nexi.client.screen.SettingsOverlay.active(event.getScreen())) return;
        if (FavoriteDrag.active(event.getScreen())) return;
        boolean modal = isOpen(event.getScreen());
        if (!modal && savedAt(event.getScreen(), event.getMouseX(), event.getMouseY()) == null) {
            return;
        }
        Component hint = nexi.client.search.SearchController.hintAt(event.getScreen(), event.getMouseX(), event.getMouseY());
        if (hint == null && modal) hint = session.hintAt(event.getMouseX(), event.getMouseY());
        if (hint == null) {
            hint = SavedSidebar.hintAt(event.getScreen(), event.getMouseX(), event.getMouseY());
        }
        var value = hint == null ? hoveredValue(event.getScreen(), event.getMouseX(), event.getMouseY()) : null;
        if (value != null && !value.type().equals(IngredientValue.ITEM)) {
            var contents = new ArrayList<net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent>();
            var lines = Ingredients.tooltip(value);
            var tile = modal ? session.tileAt(event.getMouseX(), event.getMouseY()) : null;
            if (tile != null) {
                lines = IngredientTooltips.properties(lines, tile.ingredient());
                if (tile.processing() != null) { lines = new ArrayList<>(lines); lines.addAll(ProcessingTooltips.lines(tile.processing())); }
            }
            lines.forEach(line -> contents.add(net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent.create(line.getVisualOrderText())));
            var recipe = savedRecipeAt(event.getScreen(), event.getMouseX(), event.getMouseY());
            if (recipe != null) contents.add(new RecipeTooltipComponent(recipe));
            drawingTooltip = true;
            try {
                event.getGuiGraphics().nextStratum();
                event.getGuiGraphics().tooltip(Minecraft.getInstance().font, contents, event.getMouseX(), event.getMouseY(),
                        DefaultTooltipPositioner.INSTANCE, null, ItemStack.EMPTY);
            } finally { drawingTooltip = false; }
            return;
        }
        ItemStack stack = hint == null ? hovered(event.getScreen(), event.getMouseX(), event.getMouseY()) : ItemStack.EMPTY;
        if (hint != null || !stack.isEmpty()) {
            var graphics = event.getGuiGraphics();
            var font = Minecraft.getInstance().font;
            List<Component> lines = hint == null
                    ? SavedSidebar.tooltip(event.getScreen(), event.getMouseX(), event.getMouseY(), stack) : List.of(hint);
            if (hint == null) lines = Ingredients.appendMod(lines, stack);
            if (modal && hint == null) {
                lines = IngredientTooltips.append(lines, session.tileAt(event.getMouseX(), event.getMouseY()), stack);
                if (session.tree != null) lines = session.tree.tooltip(lines, event.getMouseX(), event.getMouseY());
            }
            var contents = new ArrayList<>(ClientHooks.gatherTooltipComponents(stack,
                    lines,
                    stack.getTooltipImage(), event.getMouseX(), event.getScreen().width, event.getScreen().height, font));
            if (hint != null) {
                contents.clear();
                nexi.client.TooltipLines.wrap(hint, event.getScreen().width).forEach(line ->
                        contents.add(net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent.create(line)));
            }
            var recipe = savedRecipeAt(event.getScreen(), event.getMouseX(), event.getMouseY());
            if (modal && session.tree != null && recipe == null) recipe = session.tree.recipePreviewAt(event.getMouseX(), event.getMouseY());
            ItemStack exactOutput = modal && session.tree != null && hint != null
                    ? session.tree.itemAt(event.getMouseX(), event.getMouseY()) : stack;
            if (hint == null && recipe != null && !contents.isEmpty()) {
                contents.add(new RecipeTooltipComponent(recipe, exactOutput));
            }
            if (modal) {
                if (recipe != null && session.tree != null && hint != null) contents.add(new RecipeTooltipComponent(recipe, exactOutput));
                var costRecipe = recipe != null ? recipe : session.costRecipeAt(event.getMouseX(), event.getMouseY());
                if (costRecipe != null && costRecipe.supportsTree()) {
                    var treeCosts = session.tree == null ? null : session.tree.previewCostsAt(event.getMouseX(), event.getMouseY());
                    var costs = treeCosts == null ? session.costs(costRecipe, exactOutput) : treeCosts;
                    contents.add(new RecipeCostTooltipComponent(costs, costs.requested()));
                }
            }
            drawingTooltip = true;
            try {
                graphics.nextStratum();
                graphics.tooltip(font, contents, event.getMouseX(), event.getMouseY(), DefaultTooltipPositioner.INSTANCE,
                        stack.get(DataComponents.TOOLTIP_STYLE), stack);
            } finally {
                drawingTooltip = false;
            }
        }
    }

    private static SavedItems.@Nullable Display dragEntry(Screen screen, double x, double y) {
        var saved = savedAt(screen, x, y);
        if (saved != null) return new SavedItems.Display(saved.stack(), saved.recipe(),
                SavedSidebar.replayUses() && saved.uses(), saved.planned(), saved.ingredient());
        if (isOpen(screen)) {
            if (session.tree != null) return null;
            Tile tile = session.tileAt(x, y);
            if (tile != null && !tile.ingredient().empty()) {
                var value = tile.ingredient().valueAt(session.cycle());
                return value == null ? null : SavedItems.Display.of(value, tile.recipe(), false);
            }
            if (session.ownsPoint(x, y)) return null;
        }
        var item = InventorySidebar.hoveredValue(screen, x, y);
        if (item == null && screen instanceof ItemBrowserScreen browser) item = browser.hoveredValue(x, y);
        return item == null ? null : SavedItems.Display.of(item, null, false);
    }

    private static void render(ScreenEvent.Render.Pre event) {
        if (isOpen(event.getScreen())) {
            RecipeScreenshots.beginFrame(event.getScreen());
            // Preserve the live container, but replace its visuals while browsing recipes. This matches
            // EMI's world backdrop and bright item sidebar without invoking the native menu's removed().
            event.getGuiGraphics().nextStratum();
            event.getGuiGraphics().fill(0, 0, event.getScreen().width, event.getScreen().height, 0x90000000);
            session.render(event.getGuiGraphics(), event.getMouseX(), event.getMouseY());
            InventorySidebar.renderForRecipes(event.getScreen(), event.getGuiGraphics(), event.getMouseX(),
                    event.getMouseY(), event.getPartialTick());
            event.getGuiGraphics().extractDeferredElements(event.getMouseX(), event.getMouseY(), event.getPartialTick());
            event.setCanceled(true);
        }
    }

    private record Lookup(ItemStack item, boolean uses, @Nullable String category, int page, @Nullable IngredientValue value) {
        private Lookup(ItemStack item, boolean uses, @Nullable String category, int page) { this(item, uses, category, page, null); }
    }
    private record Navigation(Lookup lookup, @Nullable RecipeTreeView tree) {}
    private record PlacedRecipe(RecipeView recipe, Bounds bounds) {
        private Bounds fillButton() {
            return nexi.core.recipe.RecipeActionLayout.below(this.bounds).fill();
        }

        private Bounds treeButton() {
            return LibraryConfig.TREE_BUTTONS.get() ? nexi.core.recipe.RecipeActionLayout.below(this.bounds).tree() : new Bounds(0, 0, 0, 0);
        }

        private Bounds defaultButton() {
            return nexi.core.recipe.RecipeActionLayout.below(this.bounds).favorite();
        }
        private Bounds screenshotButton() {
            return nexi.core.recipe.RecipeActionLayout.below(this.bounds).screenshot();
        }
    }

    private static final class Session {
        private final Screen owner;
        private final LookupHistory<Navigation> history = new LookupHistory<>(64);
        private @Nullable RecipeTreeView tree;
        private RecipeCatalog.Snapshot catalog = RecipeCatalog.build();
        private int revision = RecipeCatalog.revision();
        private Lookup current;
        private List<RecipeView> matches = List.of();
        private List<RecipeView> filtered = List.of();
        private List<String> categories = List.of();
        private List<Tile> tiles = List.of();
        private List<PlacedRecipe> placed = List.of();
        private RecipePageLayout layout;
        private int stationCount;
        private int stationOffset;
        private int totalStations;
        private record CostKey(String id, net.neoforged.neoforge.transfer.item.ItemResource output) {}
        private final java.util.LinkedHashMap<CostKey, RecipeTreeModel> costModels = new java.util.LinkedHashMap<>();

        private MaterialPlan.Plan<net.neoforged.neoforge.transfer.item.ItemResource> costs(RecipeView recipe, ItemStack exact) {
            var output = recipe.result().stacks().stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, exact))
                    .findFirst().orElseGet(() -> recipe.result().at(this.cycle()));
            var key = new CostKey(recipe.id(), net.neoforged.neoforge.transfer.item.ItemResource.of(output));
            var model = this.costModels.get(key);
            if (model == null) {
                if (this.costModels.size() >= 8) this.costModels.remove(this.costModels.keySet().iterator().next());
                model = new RecipeTreeModel(recipe, output, this.catalog, false);
                this.costModels.put(key, model);
            } else if (model.revision() != RecipeCatalog.revision() || model.defaultsChanged()) model.refresh(this.catalog);
            return model.plan();
        }

        private @Nullable RecipeView costRecipeAt(double x, double y) {
            if (this.tree != null) return null;
            return this.placed.stream().filter(placement -> placement.treeButton().contains(x, y)).map(PlacedRecipe::recipe).findFirst().orElse(null);
        }

        private Session(Screen owner) {
            this.owner = owner;
        }

        private void filter() {
            this.matches = this.current.value() != null ? this.catalog.find(this.current.value(), this.current.uses()) : this.current.item().isEmpty() ? this.catalog.recipes()
                    : this.catalog.find(this.current.item(), this.current.uses());
            this.categories = this.matches.stream().map(nexi.client.integration.NexiPlugins::categoryId).distinct()
                    .sorted(java.util.Comparator.comparingInt(nexi.client.data.ViewerResources::categoryOrder)).toList();
            String category = this.categories.contains(this.current.category()) ? this.current.category()
                    : this.categories.isEmpty() ? null : this.categories.getFirst();
            this.current = new Lookup(this.current.item(), this.current.uses(), category, this.current.page(), this.current.value());
            this.filtered = this.matches.stream().filter(recipe -> nexi.client.integration.NexiPlugins.categoryId(recipe).equals(this.current.category())).toList();
            this.layout();
        }

        private RecipePageLayout pageLayout(int page) {
            return RecipePageLayout.fit(this.owner.width, this.owner.height,
                    this.filtered.stream().map(recipe -> RecipeRenderer.height(recipe) + nexi.core.recipe.RecipeActionLayout.HEIGHT).toList(), page,
                    Math.max(LibraryConfig.RECIPE_WIDTH.get(), this.filtered.stream().mapToInt(RecipeRenderer::width).max().orElse(118) + 32),
                    LibraryConfig.RECIPE_HEIGHT.get(), LibraryConfig.STATION_POSITION.get() == LibraryConfig.StationPosition.TOP);
        }

        private void layout() {
            this.layout = this.pageLayout(this.current.page());
            this.current = new Lookup(this.current.item(), this.current.uses(), this.current.category(), this.layout.page(), this.current.value());
            Bounds panel = this.layout.panel();
            List<Tile> tiles = new ArrayList<>();
            List<PlacedRecipe> placed = new ArrayList<>();
            for (var row : this.layout.rows()) {
                RecipeView recipe = this.filtered.get(row.index());
                int x = panel.x() + (panel.width() - RecipeRenderer.width(recipe)) / 2;
                int y = row.y();
                placed.add(new PlacedRecipe(recipe,
                        new Bounds(x, y, RecipeRenderer.width(recipe), RecipeRenderer.height(recipe))));
                tiles.addAll(RecipeRenderer.tiles(recipe, x, y));
            }
            var stations = new java.util.LinkedHashSet<IngredientValue>();
            this.filtered.forEach(recipe -> stations.addAll(recipe.station().alternatives()));
            this.stationCount = Math.min(stations.size(), Math.max(0, (panel.width() - 18) / 18));
            if (LibraryConfig.STATION_POSITION.get() == LibraryConfig.StationPosition.HIDDEN) this.stationCount = 0;
            this.totalStations = stations.size();
            this.stationOffset = Math.clamp(this.stationOffset, 0, Math.max(0, this.totalStations - this.stationCount));
            int index = 0;
            for (var value : stations.stream().skip(this.stationOffset).toList()) {
                if (index >= this.stationCount) {
                    break;
                }
                tiles.add(new Tile(new Bounds(panel.x() + 5 + index++ * 18, this.stationY() + 5, 18, 18),
                        Ingredient.typed(List.of(value)), false, true));
            }
            this.tiles = List.copyOf(tiles);
            this.placed = List.copyOf(placed);
        }

        private boolean scrollStations(double x, double y, int direction) {
            Bounds panel = this.layout.panel();
            if (this.stationCount == 0 || this.totalStations <= this.stationCount || !new Bounds(panel.x(), this.stationY(),
                    panel.width(), 28).contains(x, y)) return false;
            int last = this.totalStations - this.stationCount;
            int next = this.stationOffset + direction * this.stationCount;
            this.stationOffset = next < 0 ? last : next > last ? 0 : next;
            this.layout();
            return true;
        }

        private Bounds panelBounds() { return this.tree == null ? this.layout.panel() : this.tree.bounds(); }
        private int stationY() { return LibraryConfig.STATION_POSITION.get() == LibraryConfig.StationPosition.TOP
                ? this.layout.panel().y() + 33 : this.layout.panel().y() + this.layout.panel().height() - 28; }

        private int selectedCategory() {
            return this.categories.indexOf(this.current.category());
        }

        private int firstTab() {
            return Math.max(0, this.selectedCategory()) / this.layout.tabCapacity() * this.layout.tabCapacity();
        }

        private boolean ownsPoint(double x, double y) {
            if (this.tree != null) return this.tree.bounds().contains(x, y);
            if (this.panelBounds().contains(x, y) || this.layout.back().contains(x, y) || this.layout.forward().contains(x, y)) {
                return true;
            }
            if (this.placed.stream().anyMatch(placement -> placement.defaultButton().contains(x, y)
                    || placement.treeButton().contains(x, y) || placement.fillButton().contains(x, y) || placement.screenshotButton().contains(x, y))) return true;
            for (int index = this.firstTab(); index < Math.min(this.categories.size(), this.firstTab() + this.layout.tabCapacity()); index++) {
                if (this.layout.tab(index - this.firstTab(), index == this.selectedCategory()).contains(x, y)) {
                    return true;
                }
            }
            return this.categories.size() > this.layout.tabCapacity()
                    && (this.layout.previousTabs().contains(x, y) || this.layout.nextTabs().contains(x, y));
        }

        private boolean clickTab(double x, double y) {
            for (int index = this.firstTab(); index < Math.min(this.categories.size(), this.firstTab() + this.layout.tabCapacity()); index++) {
                if (this.layout.tab(index - this.firstTab(), index == this.selectedCategory()).contains(x, y)) {
                    this.selectCategory(this.categories.get(index));
                    return true;
                }
            }
            return false;
        }

        private boolean allInTab(double x, double y) {
            for (int index = this.firstTab(); index < Math.min(this.categories.size(), this.firstTab() + this.layout.tabCapacity()); index++) {
                if (this.layout.tab(index - this.firstTab(), index == this.selectedCategory()).contains(x, y)) {
                    return openAll(this.owner, this.categories.get(index));
                }
            }
            return false;
        }

        private boolean clickFill(MouseButtonEvent mouse) {
            var craft = CraftingGesture.mouse(mouse.button(), mouse.hasAltDown(), mouse.hasShiftDown(),
                    mouse.hasControlDown(), LibraryConfig.CRAFT_MOUSE_GESTURES.get());
            if (mouse.button() != 0 && craft == null) return false;
            for (var placement : this.placed) {
                if (placement.fillButton().contains(mouse.x(), mouse.y())) {
                    int sets = SavedRecipeAction.of(mouse.button(), mouse.hasShiftDown(), mouse.hasControlDown(), true).sets();
                    if (craft != null ? RecipeFiller.craft(this.owner, placement.recipe(), this.cycle(), craft)
                            : RecipeFiller.fill(this.owner, placement.recipe(), this.cycle(), sets)) {
                        session = null;
                    }
                    return true;
                }
            }
            return false;
        }

        private boolean clickTree(double x, double y) {
            for (var placement : this.placed) {
                if (placement.treeButton().contains(x, y)) {
                    if (!placement.recipe().supportsTree()) return true;
                    ItemStack output = placement.recipe().result().at(this.cycle());
                    if (!output.isEmpty()) {
                        this.beginTree(placement.recipe(), output);
                    }
                    return true;
                }
            }
            return false;
        }

        private void beginTree(RecipeView recipe, ItemStack output) {
            this.beginTree(recipe, output, false);
        }

        private void beginTree(RecipeView recipe, ItemStack output, boolean useDefaultRoot) {
            this.history.push(this.navigation());
            this.tree = new RecipeTreeView(this.owner, recipe, output, this.catalog, useDefaultRoot);
        }

        private boolean clickDefault(MouseButtonEvent mouse) {
            for (var placement : this.placed) {
                if (placement.defaultButton().contains(mouse.x(), mouse.y())) {
                    this.toggleDefault(placement, mouse.button() == 1);
                    return true;
                }
            }
            return false;
        }
        private boolean clickScreenshot(double x, double y) {
            for (var placement : this.placed) if (placement.screenshotButton().contains(x, y)) {
                var bounds = placement.bounds();
                return RecipeScreenshots.capture(new Bounds(bounds.x() - 4, bounds.y() - 4, bounds.width() + 8, bounds.height() + 8));
            }
            return false;
        }

        private boolean clickWidget(MouseButtonEvent mouse) {
            for (var placement : this.placed) {
                var widgets = placement.recipe().widgets();
                if (widgets == null) continue;
                for (var widget : widgets.widgets()) {
                    var bounds = widget.bounds();
                    if (!RecipeRenderer.widgetBounds(placement.recipe(), bounds, placement.bounds().x(), placement.bounds().y()).contains(mouse.x(), mouse.y())) continue;
                    try { if (widget.click(mouse.button())) return true; }
                    catch (RuntimeException | LinkageError exception) {
                        Nexi.LOGGER.warn("NEXI recipe widget click failed: {}", placement.recipe().id(), exception);
                        return true;
                    }
                }
            }
            return false;
        }

        private void toggleDefault(PlacedRecipe placement, boolean clear) {
            if (placement.recipe().informational()) return;
            ItemStack output = placement.recipe().result().at(this.cycle());
            if (clear) SavedRecipeDefaults.clear(output);
            else if (RecipeCatalog.transferRecipe(placement.recipe().id()) != null) {
                SavedRecipeDefaults.toggle(output, placement.recipe().id());
            }
        }

        private long cycle() {
            return System.currentTimeMillis() / 1000;
        }

        private @Nullable RecipeView favoriteRecipeAt(double mouseX, double mouseY) {
            if (this.tree != null) return null;
            this.layout();
            long cycle = this.cycle();
            if (this.tiles.stream().anyMatch(tile -> tile.recipe() == null
                    && tile.bounds().contains(mouseX, mouseY) && !tile.ingredient().empty())) {
                return null;
            }
            for (var placement : this.placed) {
                Bounds bounds = placement.bounds();
                // Match the recipe preview's four-pixel frame inset. The ten-pixel row gap keeps these
                // expanded regions disjoint, so adjacent recipes never compete for the favorite shortcut.
                if (new Bounds(bounds.x() - 4, bounds.y() - 4, bounds.width() + 8, bounds.height() + 8)
                        .contains(mouseX, mouseY)) {
                    return placement.recipe();
                }
            }
            return null;
        }

        private ItemStack itemAt(double mouseX, double mouseY) {
            if (this.tree != null) return this.tree.itemAt(mouseX, mouseY);
            Tile tile = this.tileAt(mouseX, mouseY);
            return tile == null ? ItemStack.EMPTY : tile.ingredient().at(this.cycle());
        }

        private @Nullable Tile tileAt(double mouseX, double mouseY) {
            if (this.tree != null) return null;
            this.layout();
            return this.tiles.stream().filter(tile -> tile.bounds().contains(mouseX, mouseY))
                    .findFirst().orElse(null);
        }

        private void page(int delta) {
            this.current = new Lookup(this.current.item(), this.current.uses(), this.current.category(),
                    Math.floorMod(this.layout.page() + delta, this.layout.pageCount()), this.current.value());
            this.layout();
        }

        private void selectCategory(String category) {
            this.current = new Lookup(this.current.item(), this.current.uses(), category, 0, this.current.value());
            this.filter();
        }

        private boolean focusRecipe(String id) {
            RecipeView recipe = this.matches.stream().filter(candidate -> candidate.id().equals(id)).findFirst().orElse(null);
            if (recipe == null) {
                return false;
            }
            this.selectCategory(nexi.client.integration.NexiPlugins.categoryId(recipe));
            int target = this.filtered.indexOf(recipe);
            for (int page = 0; page < this.layout.pageCount(); page++) {
                var candidate = this.pageLayout(page);
                if (candidate.rows().stream().anyMatch(row -> row.index() == target)) {
                    this.current = new Lookup(this.current.item(), this.current.uses(), this.current.category(), page, this.current.value());
                    this.layout();
                    return true;
                }
            }
            return false;
        }

        private void category(int delta) {
            if (!this.categories.isEmpty()) {
                this.selectCategory(this.categories.get(Math.floorMod(this.selectedCategory() + delta, this.categories.size())));
            }
        }

        private void tabPage(int delta) {
            if (!this.categories.isEmpty()) {
                int capacity = this.layout.tabCapacity();
                int groups = (this.categories.size() + capacity - 1) / capacity;
                int group = Math.floorMod(this.firstTab() / capacity + delta, groups);
                this.selectCategory(this.categories.get(group * capacity));
            }
        }

        private void allInCategory() {
            openAll(this.owner, this.current.category());
        }

        private Navigation navigation() {
            // History retains the camera and choices, never an in-progress mouse drag.
            if (this.tree != null) this.tree.release();
            return new Navigation(this.current, this.tree);
        }

        private void restore(Navigation navigation) {
            this.current = navigation.lookup();
            this.tree = navigation.tree();
            this.filter();
            if (this.tree != null) this.tree.refresh(this.catalog);
        }

        private void back() {
            var previous = this.history.back(this.navigation());
            if (previous.isEmpty()) {
                session = null;
            } else {
                this.restore(previous.get());
            }
        }

        private void forward() {
            this.history.forward(this.navigation()).ifPresent(this::restore);
        }

        private ItemStack categoryIcon(String id) {
            var custom = nexi.client.integration.NexiPlugins.category(id);
            if (custom != null) return Ingredients.asItem(custom.icon());
            Kind category = Kind.valueOf(id.substring(id.indexOf(':' ) + 1).toUpperCase(java.util.Locale.ROOT));
            return (switch (category) {
                case CRAFTING -> Items.CRAFTING_TABLE;
                case SMELTING -> Items.FURNACE;
                case BLASTING -> Items.BLAST_FURNACE;
                case SMOKING -> Items.SMOKER;
                case CAMPFIRE -> Items.CAMPFIRE;
                case STONECUTTING -> Items.STONECUTTER;
                case SMITHING -> Items.SMITHING_TABLE;
                case FUEL -> Items.COAL;
                case COMPOSTING -> Items.COMPOSTER;
                case BREWING -> Items.BREWING_STAND;
                case ANVIL -> Items.ANVIL;
                case GRINDSTONE -> Items.GRINDSTONE;
                case WORLD -> Items.GRASS_BLOCK;
                case INFORMATION -> Items.WRITABLE_BOOK;
                case TAG -> Items.NAME_TAG;
                case MOB_DROPS -> Items.ROTTEN_FLESH;
            }).getDefaultInstance();
        }

        private @Nullable Component hintAt(double mouseX, double mouseY) {
            if (this.tree != null) return this.tree.hint(mouseX, mouseY);
            if (LibraryConfig.HELP_LEVEL.get() == LibraryConfig.HelpLevel.NONE && this.placed.stream().noneMatch(placement ->
                    placement.fillButton().contains(mouseX, mouseY) || placement.bounds().contains(mouseX, mouseY))) return null;
            if (this.layout.back().contains(mouseX, mouseY)) {
                return Component.translatable("screen.nexi.back");
            }
            if (this.layout.forward().contains(mouseX, mouseY)) {
                return Component.translatable("screen.nexi.forward");
            }
            if (this.layout.categoryName().contains(mouseX, mouseY) && this.current.category() != null) {
                return Component.translatable("screen.nexi.view_category");
            }
            for (int index = this.firstTab(); index < Math.min(this.categories.size(), this.firstTab() + this.layout.tabCapacity()); index++) {
                if (this.layout.tab(index - this.firstTab(), index == this.selectedCategory()).contains(mouseX, mouseY)) {
                    var title = nexi.client.integration.NexiPlugins.categoryTitle(this.categories.get(index)).copy();
                    if (LibraryConfig.HELP_LEVEL.get() == LibraryConfig.HelpLevel.FULL) title.append("\n").append(Component.translatable("screen.nexi.category_help"));
                    return title;
                }
            }
            for (var placement : this.placed) {
                RecipeView recipe = placement.recipe();
                Bounds bounds = placement.bounds();
                if (placement.screenshotButton().contains(mouseX, mouseY)) return Component.translatable("key.nexi.recipe_screenshot");
                if (LibraryConfig.DEVELOPER.get() && bounds.contains(mouseX, mouseY) && this.tileAt(mouseX, mouseY) == null) {
                    return Component.literal(recipe.id() + "\nCategory: " + nexi.client.integration.NexiPlugins.categoryId(recipe)
                            + "\nDefault: " + SavedRecipeDefaults.recipe(recipe.result().at(this.cycle()))
                            + "\nCustom layout: " + (recipe.widgets() != null) + "; cost decorator: " + (recipe.costEffects() != null));
                }
                if (recipe.widgets() != null) for (var widget : recipe.widgets().widgets()) {
                    var local = widget.bounds();
                    if (RecipeRenderer.widgetBounds(recipe, local, bounds.x(), bounds.y()).contains(mouseX, mouseY)) {
                        try {
                            var lines = widget.tooltip();
                            if (!lines.isEmpty()) return Component.empty().append(lines.stream().reduce(Component.empty(),
                                    (left, right) -> left.copy().append(left.getString().isEmpty() ? "" : "\n").append(right)));
                        } catch (RuntimeException | LinkageError exception) { /* Plugin failure must not steal native input. */ }
                    }
                }
                if (placement.fillButton().contains(mouseX, mouseY)) {
                    return RecipeFiller.hint(this.owner, recipe, this.cycle());
                }
                if (placement.treeButton().contains(mouseX, mouseY)) return Component.translatable(!recipe.supportsTree()
                        ? "screen.nexi.processing_no_tree" : "screen.nexi.tree.open");
                if (placement.defaultButton().contains(mouseX, mouseY)) {
                    if (RecipeCatalog.transferRecipe(recipe.id()) == null) {
                        return Component.translatable("screen.nexi.default_unavailable");
                    }
                    String saved = SavedRecipeDefaults.recipe(recipe.result().at(this.cycle()));
                    var hint = Component.translatable(recipe.id().equals(saved)
                            ? "screen.nexi.default_unset_help" : "screen.nexi.default_set_help");
                    if (saved != null) hint.append("\n").append(Component.translatable("screen.nexi.default_current", saved));
                    return hint;
                }
                if (recipe.informational() && bounds.contains(mouseX, mouseY) && this.tileAt(mouseX, mouseY) == null) {
                    return ProcessingTooltips.hint(recipe.processing());
                }
                if (recipe.kind() == Kind.CRAFTING && !recipe.grid().shaped()
                        && new Bounds(bounds.x() + 97, bounds.y(), 16, 13).contains(mouseX, mouseY)) {
                    return Component.translatable("screen.nexi.shapeless");
                }
                if (recipe.duration() > 0 && new Bounds(bounds.x() + 24, bounds.y() + 5, 24, 17).contains(mouseX, mouseY)) {
                    return Component.translatable("screen.nexi.cooking_time", String.format(Locale.ROOT, "%.1f", recipe.duration() / 20f));
                }
            }
            return null;
        }

        private void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
            if (this.revision != RecipeCatalog.revision()) {
                this.catalog = RecipeCatalog.build();
                this.revision = RecipeCatalog.revision();
                this.costModels.clear();
                this.filter();
            }
            if (this.tree != null) {
                this.tree.refresh(this.catalog);
                this.tree.render(graphics, mouseX, mouseY);
                return;
            }
            this.layout();
            Bounds panel = this.layout.panel();
            var font = Minecraft.getInstance().font;
            graphics.nextStratum();
            EmiGui.patch(graphics, panel, 0, 0, 4, 1);
            for (int index = this.firstTab(); index < Math.min(this.categories.size(), this.firstTab() + this.layout.tabCapacity()); index++) {
                boolean selected = index == this.selectedCategory();
                Bounds tab = this.layout.tab(index - this.firstTab(), selected);
                EmiGui.patch(graphics, tab, selected ? 9 : 18, 0, 4, 1);
                var customCategory = nexi.client.integration.NexiPlugins.category(this.categories.get(index));
                if (customCategory == null) graphics.item(this.categoryIcon(this.categories.get(index)), tab.x() + 4, tab.y() + 4);
                else Ingredients.render(graphics, customCategory.icon(), tab.x() + 4, tab.y() + 4, 16, 16, this.cycle());
            }
            EmiGui.patch(graphics, this.layout.categoryName(), 0, 16, 3, 6);
            EmiGui.patch(graphics, new Bounds(panel.x() + 19, panel.y() + 19, panel.width() - 38, 12), 0, 16, 3, 6);
            Component heading = this.current.category() == null ? Component.translatable("screen.nexi.no_recipes") : nexi.client.integration.NexiPlugins.categoryTitle(this.current.category());
            graphics.centeredText(font, font.plainSubstrByWidth(heading.getString(), panel.width() - 40),
                    panel.x() + panel.width() / 2, panel.y() + 7,
                    this.layout.categoryName().contains(mouseX, mouseY) ? 0xFF22FFFF : 0xFFFFFFFF);
            graphics.centeredText(font, (this.layout.page() + 1) + " / " + this.layout.pageCount(),
                    panel.x() + panel.width() / 2, panel.y() + 21, 0xFFFFFFFF);
            EmiGui.arrow(graphics, this.layout.previousCategory(), true, this.categories.size() > 1, mouseX, mouseY);
            EmiGui.arrow(graphics, this.layout.nextCategory(), false, this.categories.size() > 1, mouseX, mouseY);
            EmiGui.arrow(graphics, this.layout.previousPage(), true, this.layout.pageCount() > 1, mouseX, mouseY);
            EmiGui.arrow(graphics, this.layout.nextPage(), false, this.layout.pageCount() > 1, mouseX, mouseY);
            EmiGui.arrow(graphics, this.layout.back(), true, true, mouseX, mouseY);
            EmiGui.arrow(graphics, this.layout.forward(), false, this.history.canForward(), mouseX, mouseY);
            if (this.categories.size() > this.layout.tabCapacity()) {
                EmiGui.arrow(graphics, this.layout.previousTabs(), true, true, mouseX, mouseY);
                EmiGui.arrow(graphics, this.layout.nextTabs(), false, true, mouseX, mouseY);
            }
            if (this.stationCount > 0) {
                EmiGui.patch(graphics, new Bounds(panel.x(), this.stationY(), 10 + this.stationCount * 18, 28),
                        58, 0, 5, 1);
                if (this.totalStations > this.stationCount) graphics.text(font, "↕", panel.x() + panel.width() - 10,
                        this.stationY() + 10, 0xFFFFFFFF);
            }
            for (var placement : this.placed) {
                RecipeRenderer.decorations(graphics, placement.recipe(), placement.bounds().x(), placement.bounds().y());
                EmiGui.fillButton(graphics, placement.fillButton(),
                        RecipeFiller.buttonEnabled(this.owner, placement.recipe(), this.cycle()), mouseX, mouseY);
                EmiGui.screenshotButton(graphics, placement.screenshotButton(), mouseX, mouseY);
                EmiGui.treeButton(graphics, placement.treeButton(), placement.recipe().supportsTree(), mouseX, mouseY);
                EmiGui.defaultButton(graphics, placement.defaultButton(),
                        placement.recipe().id().equals(SavedRecipeDefaults.recipe(placement.recipe().result().at(this.cycle()))),
                        RecipeCatalog.transferRecipe(placement.recipe().id()) != null, mouseX, mouseY);
            }
            for (Tile tile : this.tiles) {
                RecipeRenderer.tile(graphics, tile, this.cycle(), mouseX, mouseY);
            }
            // Retained item models can cover same-stratum fills. Keep missing-input tint above icons,
            // only for the hovered fill button, without tinting outputs, fuel or workstation icons.
            graphics.nextStratum();
            for (var placement : this.placed) {
                if (placement.fillButton().contains(mouseX, mouseY)) {
                    RecipeRenderer.missing(graphics, placement.recipe(), placement.bounds().x(), placement.bounds().y());
                }
            }
            if (this.filtered.isEmpty()) {
                graphics.centeredText(font, Component.translatable("screen.nexi.no_recipes"),
                        panel.x() + panel.width() / 2, panel.y() + 60, 0xFFFFFFFF);
            }
            if (!this.catalog.complete()) {
                graphics.centeredText(font, Component.translatable("screen.nexi.partial_recipes_short"),
                        panel.x() + panel.width() / 2, panel.y() + panel.height() + 7, 0xFFCCCCCC);
            }
        }
    }
}
