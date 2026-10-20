package nexi.client.compat;

import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.WidgetBase;
import vstorage.compat.sophisticated.BackpackRecipeTransfer;
import vstorage.compat.sophisticated.BackpackTerminalContainer;
import vstorage.compat.sophisticated.BackpackTerminalTab;
import vstorage.client.BackpackStripView;
import net.minecraft.world.item.ItemStack;
import nexi.core.grid.SidebarLayout.Bounds;
import org.jspecify.annotations.Nullable;

/** Isolated from ordinary VStorage terminals, which do not require Sophisticated Core. */
final class VStorageBackpacks {
    private VStorageBackpacks() {}

    private static final java.lang.reflect.@Nullable Field WORKSTATION_PAGE = workstationField();
    private static final java.lang.reflect.@Nullable Method SEARCH_FOCUSED = searchMethod();

    private static java.lang.reflect.@Nullable Method searchMethod() {
        try {
            var method = BackpackTerminalTab.class.getDeclaredMethod("isSearchFocused");
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            nexi.Nexi.LOGGER.warn("NEXI cannot read VStorage backpack search focus", exception);
            return null;
        }
    }

    static boolean searchFocused(Screen screen) {
        var tab = tab(screen);
        if (tab == null || SEARCH_FOCUSED == null) return false;
        try {
            return (boolean) SEARCH_FOCUSED.invoke(tab);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    private static java.lang.reflect.@Nullable Field workstationField() {
        try {
            var field = BackpackTerminalTab.class.getDeclaredField("stationPage");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            nexi.Nexi.LOGGER.warn("NEXI cannot read VStorage backpack workstation page", exception);
            return null;
        }
    }

    static @Nullable Object workstationPage(Screen screen) {
        var tab = tab(screen);
        if (tab == null || WORKSTATION_PAGE == null) return null;
        try {
            return WORKSTATION_PAGE.get(tab);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return null;
        }
    }

    static @Nullable BackpackTerminalTab tab(Screen screen) {
        if (!(screen instanceof StorageScreenBase<?> storage) || storage.getUpgradeSettingsControl() == null) {
            return null;
        }
        return storage.getUpgradeSettingsControl().children().stream()
                .filter(BackpackTerminalTab.class::isInstance).map(BackpackTerminalTab.class::cast)
                .filter(BackpackTerminalTab::terminalOpen).findFirst().orElse(null);
    }

    static @Nullable BackpackTerminalContainer container(Screen screen) {
        if (!(screen instanceof StorageScreenBase<?> storage)) {
            return null;
        }
        return storage.getMenu().getUpgradeContainers().values().stream()
                .filter(BackpackTerminalContainer.class::isInstance).map(BackpackTerminalContainer.class::cast)
                .filter(BackpackTerminalContainer::isOpen).findFirst().orElse(null);
    }

    static List<Slot> sources(Screen screen, BackpackTerminalContainer crafting, Player player) {
        return BackpackRecipeTransfer.sources(((StorageScreenBase<?>) screen).getMenu(), crafting, player);
    }

    static List<Bounds> exclusions(Screen screen) {
        var tab = tab(screen);
        if (tab == null) {
            return List.of();
        }
        var bounds = new java.util.ArrayList<Bounds>();
        bounds.add(new Bounds(tab.getX(), tab.getY(), tab.getWidth(), tab.getHeight()));
        // Keep controls drawn beyond the main window (search-sync and equipment rails) native too.
        // Core's widgets are not AbstractWidget, so the generic vanilla-widget walk cannot see them.
        for (var child : tab.children()) {
            if (child instanceof WidgetBase widget
                    && widget.isMouseOver(widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0)) {
                bounds.add(new Bounds(widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight()));
            }
        }
        return List.copyOf(bounds);
    }

    static ItemStack hovered(Screen screen, double x, double y) {
        var tab = tab(screen);
        var cell = tab == null ? null : tab.hoveredCell(x, y);
        return cell == null ? ItemStack.EMPTY : cell.resource().toStack();
    }

    static VStorageScreens.@Nullable Context context(Screen screen) {
        var tab = tab(screen);
        var crafting = tab == null ? null : container(screen);
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (crafting == null || player == null) {
            return null;
        }
        return new VStorageScreens.Context(tab, crafting.getRecipeSlots(), sources(screen, crafting, player),
                BackpackStripView.connected() ? BackpackStripView.entries() : List.of());
    }
}
