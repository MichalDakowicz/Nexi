package nexi.compat.vstorage;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.core.recipe.IngredientAllocation.Supply;
import nexi.network.FillStationRecipePayload;
import nexi.recipe.CraftingTransfer.Status;
import nexi.recipe.WorkstationTransfers;
import vstorage.compat.sophisticated.SophisticatedSupport;
import vstorage.menu.TerminalMenu;
import vstorage.network.NetworkGraphData;
import vstorage.network.graph.NetworkStatus;
import vstorage.routing.NetworkRouter;
import vstorage.station.StationLinks;
import vstorage.station.StationSession;
import vstorage.wireless.WirelessReach;
import org.jspecify.annotations.Nullable;

/** Optional common-side bridge. The host stays open; only selected native workstation inputs can change. */
public final class StationTransfer {
    private StationTransfer() {}

    public static @Nullable TerminalMenu delegate(Player player) {
        if (player.containerMenu instanceof TerminalMenu terminal) return terminal;
        return ModList.get().isLoaded("sophisticatedcore")
                ? SophisticatedSupport.workstationMenu(player, player.containerMenu.containerId).orElse(null) : null;
    }

    public static List<Slot> sources(Player player) {
        if (player.containerMenu instanceof TerminalMenu terminal) {
            return terminal.slots.stream().filter(slot -> slot.container == player.getInventory()
                    && slot.getSlotIndex() >= 0 && slot.getSlotIndex() < 36).toList();
        }
        return ModList.get().isLoaded("sophisticatedcore") ? BackpackSources.slots(player) : List.of();
    }

    public static void fill(ServerPlayer player, FillStationRecipePayload payload) {
        var request = payload.request();
        var host = player.containerMenu;
        var page = delegate(player);
        var session = StationSession.of(player);
        if (!player.isAlive() || player.isSpectator() || host.containerId != request.containerId()
                || host.getStateId() != request.stateId() || !host.stillValid(player) || page == null
                || !page.stillValid(player) || page.inlineStation() == null || session == null
                || page.inlineStationPos() != payload.stationPos() || session.stationPos() != payload.stationPos()
                || session.terminalPos() != page.pos().asLong()) {
            report(player, Status.STALE_MENU);
            return;
        }
        if (!host.getCarried().isEmpty()) {
            report(player, Status.CURSOR_OCCUPIED);
            return;
        }
        var level = player.level().getServer().getLevel(session.networkDimension());
        if (level == null || !level.isLoaded(BlockPos.of(session.stationPos()))) {
            report(player, Status.STALE_MENU);
            return;
        }
        var data = NetworkGraphData.get(level);
        int network = data.networkAt(page.pos());
        if (session.wireless()) {
            var link = session.wirelessLink();
            var reach = link == null ? null : WirelessReach.resolve(player.level(), link, player);
            if (reach == null || !reach.connected() || !link.dimension().equals(level.dimension())) {
                report(player, Status.STALE_MENU);
                return;
            }
            network = reach.network();
        }
        var adopted = StationLinks.resolve(level, data, network, BlockPos.of(session.stationPos()));
        var station = page.inlineStation();
        var handler = WorkstationTransfers.handler(station);
        // The menu may outlive replacement of even the same block type until VStorage's next periodic
        // check. Require the actual current block entity, not merely a matching position/menu class.
        if (data.statusOf(network) != NetworkStatus.ACTIVE || adopted == null
                || adopted.link().asLong() != session.linkPos() || handler == null
                || !handler.validStation(level, BlockPos.of(session.stationPos()), station)) {
            report(player, Status.STALE_MENU);
            return;
        }
        if (request.output().isEmpty() || request.outputCount() < 1
                || request.outputCount() > request.output().getMaxStackSize()) {
            report(player, Status.OUTPUT_MISMATCH);
            return;
        }
        var manager = player.level().getServer().getRecipeManager();
        var holder = manager.byKey(ResourceKey.create(Registries.RECIPE, request.recipe())).orElse(null);
        if (holder == null) {
            report(player, Status.UNSUPPORTED_RECIPE);
            return;
        }
        var recipe = holder.value();
        var ingredients = recipe.placementInfo().ingredients();
        var stock = new ArrayList<Supply<ItemResource>>();
        var aggregate = data.index().aggregate(data.wiring().linksIn(network));
        for (var entry : aggregate.object2LongEntrySet()) {
            var resource = entry.getKey();
            if (entry.getLongValue() <= 0 || ingredients.stream().noneMatch(input -> input.test(resource.toStack()))) continue;
            int available = NetworkRouter.extract(level, data, network, resource,
                    (int) Math.min(Integer.MAX_VALUE, entry.getLongValue()), session.terminalPos(), false, true).moved();
            if (available > 0) stock.add(new Supply<>(resource, available));
        }
        var plan = handler.prepare(player, station, sources(player), stock, recipe,
                request.output().toStack(request.outputCount()), request.requestedSets());
        var prepared = plan.prepared();
        if (prepared.status() != Status.READY) {
            report(player, prepared.status());
            return;
        }
        if (!handler.matches(player, station, holder, prepared)) {
            report(player, Status.OUTPUT_MISMATCH);
            return;
        }
        var borrowed = new ArrayList<Supply<ItemResource>>();
        boolean committed = false;
        try {
            for (var withdrawal : plan.withdrawals()) {
                int moved = NetworkRouter.extract(level, data, network, withdrawal.resource(), withdrawal.count(),
                        session.terminalPos(), false, false).moved();
                if (moved > 0) borrowed.add(new Supply<>(withdrawal.resource(), moved));
                if (moved != withdrawal.count()) {
                    report(player, Status.MISSING_INPUTS);
                    return;
                }
            }
            if (player.containerMenu != host || delegate(player) != page || page.inlineStation() != station
                    || !page.stillValid(player)) {
                report(player, Status.STALE_MENU);
                return;
            }
            for (int index = 0; index < prepared.slots().size(); index++) {
                if (!ItemStack.matches(prepared.slots().get(index).getItem(), prepared.before().get(index))) {
                    report(player, Status.STALE_MENU);
                    return;
                }
            }
            // Fuel and result are absent from physical snapshots. The handler may only recompute native
            // preview/selection; a failed selection restores inputs before the network loan is returned.
            committed = WorkstationTransfers.apply(player, station, holder, prepared);
            if (!committed) {
                report(player, Status.OUTPUT_MISMATCH);
                return;
            }
        } finally {
            if (!committed) {
                for (var item : borrowed) {
                    int restored = NetworkRouter.insert(level, data, network, item.resource(), item.count(), false, false).moved();
                    ItemStack remainder = item.resource().toStack(item.count() - restored);
                    if (!remainder.isEmpty() && !player.getInventory().add(remainder)) player.drop(remainder, false);
                }
            }
            player.getInventory().setChanged();
            station.broadcastChanges();
            page.broadcastChanges();
            host.broadcastChanges();
        }
        player.resetLastActionTime();
        player.sendSystemMessage(Component.translatable("transfer.nexi.filled"), true);
    }

    private static void report(ServerPlayer player, Status status) {
        player.sendSystemMessage(Component.translatable(status.translationKey()), true);
    }
}
