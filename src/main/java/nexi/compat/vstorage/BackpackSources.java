package nexi.compat.vstorage;

import java.util.List;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import vstorage.compat.sophisticated.BackpackRecipeTransfer;
import vstorage.compat.sophisticated.BackpackTerminalContainer;

/** Loaded only when Core is present. Reuse VStorage's locked-slot and upgrade exclusions. */
final class BackpackSources {
    private BackpackSources() {}

    static List<Slot> slots(Player player) {
        if (!(player.containerMenu instanceof StorageContainerMenuBase<?> owner)) return List.of();
        var crafting = owner.getUpgradeContainers().values().stream()
                .filter(BackpackTerminalContainer.class::isInstance).map(BackpackTerminalContainer.class::cast)
                .filter(BackpackTerminalContainer::isOpen).findFirst().orElse(null);
        return crafting == null ? List.of() : BackpackRecipeTransfer.sources(owner, crafting, player);
    }
}
