package nexi.client.compat;

import java.util.List;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.BlastFurnaceMenu;
import net.minecraft.world.inventory.FurnaceMenu;
import net.minecraft.world.inventory.SmokerMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.common.NeoForge;
import nexi.client.recipe.RecipeCatalog;
import nexi.client.recipe.RecipeFiller;
import nexi.client.recipe.RecipeOverlay;
import nexi.client.recipe.RecipeView;
import nexi.compat.vstorage.StationTransfer;
import nexi.core.recipe.StationHandoff;
import vstorage.menu.TerminalMenu;
import vstorage.network.payload.StationActionPayload;
import vstorage.network.sync.StationEntry;
import org.jspecify.annotations.Nullable;

/** Native page navigation followed by the existing guarded fill; never predicts child slots. */
final class VStorageAutoFill {
    private static final long TIMEOUT = TimeUnit.SECONDS.toNanos(6);
    private static @Nullable Pending pending;

    private VStorageAutoFill() {}

    private static final class Pending {
        private final Screen owner;
        private final AbstractContainerMenu host;
        private final TerminalMenu page;
        private final Object level;
        private final int revision = RecipeCatalog.revision();
        private final long started = System.nanoTime();
        private final long origin;
        private final String recipe;
        private final ItemStack output;
        private final int sets;
        private final @Nullable Item required;
        private final @Nullable List<StationEntry> previousList;
        private @Nullable StationHandoff handoff;
        private long target = StationHandoff.HOME;

        private Pending(Screen owner, AbstractContainerMenu host, TerminalMenu page, RecipeView recipe,
                ItemStack output, int sets, @Nullable Item required) {
            this.owner = owner;
            this.host = host;
            this.page = page;
            this.level = Minecraft.getInstance().level;
            this.origin = page.inlineStationPos();
            this.recipe = recipe.id();
            this.output = output.copy();
            this.sets = sets;
            this.required = required;
            this.previousList = page.stations();
            if (required == null) this.handoff = new StationHandoff(this.origin, this.target, this.started, TIMEOUT);
        }
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(VStorageAutoFill::tick);
        NeoForge.EVENT_BUS.addListener(VStorageAutoFill::close);
        NeoForge.EVENT_BUS.addListener(VStorageAutoFill::logout);
    }

    static void cancel() { pending = null; }

    static @Nullable Item required(RecipeView recipe) {
        return switch (recipe.kind()) {
            case SMELTING -> Items.FURNACE;
            case BLASTING -> Items.BLAST_FURNACE;
            case SMOKING -> Items.SMOKER;
            case STONECUTTING -> Items.STONECUTTER;
            case SMITHING -> Items.SMITHING_TABLE;
            default -> null;
        };
    }

    static boolean matches(@Nullable AbstractContainerMenu menu, @Nullable Item item) {
        if (item == null) return menu == null;
        if (item == Items.FURNACE) return menu != null && menu.getClass() == FurnaceMenu.class;
        if (item == Items.BLAST_FURNACE) return menu != null && menu.getClass() == BlastFurnaceMenu.class;
        if (item == Items.SMOKER) return menu != null && menu.getClass() == SmokerMenu.class;
        return item == Items.STONECUTTER && menu instanceof StonecutterMenu
                || item == Items.SMITHING_TABLE && menu instanceof SmithingMenu;
    }

    static WorkspaceScreens.Transfer route(Screen owner, RecipeView recipe, ItemStack output, int sets, @Nullable Item required) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null || !connection.hasChannel(StationActionPayload.TYPE)) {
            return new WorkspaceScreens.Transfer(false, Component.translatable("transfer.nexi.vstorage_unavailable"), () -> {});
        }
        return new WorkspaceScreens.Transfer(true, Component.translatable(required == null
                ? "transfer.nexi.select_crafting" : "transfer.nexi.select_workstation"), () -> {
            var client = Minecraft.getInstance();
            if (client.player == null || client.level == null || client.getConnection() == null
                    || !client.player.isAlive() || client.player.isSpectator()
                    || !(owner instanceof AbstractContainerScreen<?> container)
                    || client.gui.screen() != owner || container.getMenu() != client.player.containerMenu
                    || !container.getMenu().getCarried().isEmpty()) return;
            var page = StationTransfer.delegate(client.player);
            if (page == null) return;
            pending = new Pending(owner, container.getMenu(), page, recipe, output, sets, required);
            // Refresh the authoritative list on an actual click, never per recipe button/frame. Comparing
            // snapshot identity below distinguishes this reply from a cached list drawn earlier.
            ClientPacketDistributor.sendToServer(new StationActionPayload(container.getMenu().containerId,
                    required == null ? StationActionPayload.Action.CRAFTING : StationActionPayload.Action.LIST, 0));
        });
    }

    private static void close(ScreenEvent.Closing event) {
        if (pending != null && pending.owner == event.getScreen()) cancel();
    }

    private static void logout(ClientPlayerNetworkEvent.LoggingOut event) { cancel(); }

    private static void tick(ClientTickEvent.Post event) {
        var current = pending;
        if (current == null) return;
        var client = Minecraft.getInstance();
        if (client.player == null || client.level != current.level || client.gui.screen() != current.owner
                || client.player.containerMenu != current.host || StationTransfer.delegate(client.player) != current.page
                || !current.host.getCarried().isEmpty() || RecipeCatalog.revision() != current.revision
                || RecipeOverlay.isOpen(current.owner)) {
            cancel();
            return;
        }
        long now = System.nanoTime();
        if (now - current.started >= TIMEOUT) { fail("transfer.nexi.station_timeout"); return; }
        if (current.handoff == null) {
            long selected = current.page.inlineStationPos();
            // No OPEN has been sent while waiting for LIST, so any page change here is a newer action.
            if (selected != current.origin) { cancel(); return; }
            var rows = current.page.stations();
            if (rows == null || rows == current.previousList) return;
            var candidates = rows.stream().map(row -> new StationHandoff.Candidate<>(row.linkPos(), row.stationPos(),
                    row.icon().toStack().getItem(), row.loaded(), row.linked())).toList();
            var target = StationHandoff.choose(candidates, current.required, selected);
            if (target.isEmpty()) { fail("transfer.nexi.no_linked_workstation"); return; }
            current.target = target.getAsLong();
            current.handoff = new StationHandoff(selected, current.target, current.started, TIMEOUT);
            ClientPacketDistributor.sendToServer(new StationActionPayload(current.host.containerId,
                    StationActionPayload.Action.OPEN, current.target));
            return;
        }
        switch (current.handoff.observe(true, current.page.inlineStationPos(),
                matches(current.page.inlineStation(), current.required), now)) {
            case WAIT -> {}
            case CANCEL -> cancel();
            case TIMEOUT -> fail("transfer.nexi.station_timeout");
            case FILL -> {
                // Resolve the saved exact output against the current catalog and current host state only
                // after native page/slot sync. Clearing first guarantees this cannot recursively reroute.
                cancel();
                RecipeFiller.fillSaved(current.owner, current.recipe, current.output, current.sets);
            }
        }
    }

    private static void fail(String key) {
        cancel();
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.translatable(key));
    }
}
