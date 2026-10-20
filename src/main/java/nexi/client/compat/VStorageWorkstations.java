package nexi.client.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Optional;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import nexi.Nexi;
import nexi.compat.vstorage.StationTransfer;
import org.jspecify.annotations.Nullable;
import vstorage.client.screen.TerminalScreen;

/** Read-only access to the host's actual clipped/scaled hit test; no copied viewport geometry. */
final class VStorageWorkstations {
    private VStorageWorkstations() {}

    private record PageAccess(Method slotAt, Field screen, Field drawnMenu) {}

    // VStorage does not expose this hit test publicly. Cache class metadata only, never a page, menu,
    // player or world. A changed private API disables this optional hover bridge instead of breaking UI.
    private static final ClassValue<Optional<PageAccess>> ACCESS = new ClassValue<>() {
        @Override
        protected Optional<PageAccess> computeValue(Class<?> type) {
            try {
                var slotAt = type.getDeclaredMethod("inlineSlotAt", double.class, double.class);
                var screen = type.getDeclaredField("inlineScreen");
                var drawnMenu = type.getDeclaredField("drawnInlineMenu");
                slotAt.setAccessible(true);
                screen.setAccessible(true);
                drawnMenu.setAccessible(true);
                return Optional.of(new PageAccess(slotAt, screen, drawnMenu));
            } catch (ReflectiveOperationException | RuntimeException exception) {
                Nexi.LOGGER.warn("NEXI cannot read VStorage workstation hover for {}", type.getName(), exception);
                return Optional.empty();
            }
        }
    };

    static ItemStack hovered(Screen owner, double x, double y) {
        Object page = page(owner);
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (page == null || player == null) return ItemStack.EMPTY;
        var delegate = StationTransfer.delegate(player);
        var station = delegate == null ? null : delegate.inlineStation();
        if (station == null) return ItemStack.EMPTY;
        var access = ACCESS.get(page.getClass()).orElse(null);
        if (access == null) return ItemStack.EMPTY;
        try {
            if (access.drawnMenu().get(page) != station) return ItemStack.EMPTY;
            int index = (int) access.slotAt().invoke(page, x, y);
            return index >= 0 && index < station.slots.size() && station.getSlot(index).isActive()
                    ? station.getSlot(index).getItem() : ItemStack.EMPTY;
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return ItemStack.EMPTY;
        }
    }

    static boolean textFocused(Screen owner) {
        Object page = page(owner);
        if (page == null) return false;
        var access = ACCESS.get(page.getClass()).orElse(null);
        if (access == null) return false;
        try {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            var delegate = player == null ? null : StationTransfer.delegate(player);
            if (delegate == null || delegate.inlineStation() == null
                    || access.drawnMenu().get(page) != delegate.inlineStation()) return false;
            return access.screen().get(page) instanceof Screen screen && textFocused(screen, 16);
        } catch (ReflectiveOperationException | RuntimeException exception) {
            return false;
        }
    }

    private static boolean textFocused(GuiEventListener listener, int depth) {
        return listener instanceof EditBox box && box.isFocused()
                || depth > 0 && listener instanceof ContainerEventHandler parent && parent.getFocused() != null
                        && textFocused(parent.getFocused(), depth - 1);
    }

    static boolean textFocused(GuiEventListener listener) {
        return textFocused(listener, 16);
    }

    private static @Nullable Object page(Screen owner) {
        if (owner instanceof TerminalScreen) return owner;
        return net.neoforged.fml.ModList.get().isLoaded("sophisticatedcore")
                ? VStorageBackpacks.workstationPage(owner) : null;
    }
}
