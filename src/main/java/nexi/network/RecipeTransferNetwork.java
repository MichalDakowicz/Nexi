package nexi.network;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.gamerules.GameRules;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import nexi.Nexi;
import nexi.recipe.CraftingTransfer;
import nexi.recipe.CraftingTransfer.Status;
import nexi.recipe.WorkstationTransfers;

/** Optional channel keeps read-only browsing available on servers without NEXI. Runs on the main thread. */
public final class RecipeTransferNetwork {
    private RecipeTransferNetwork() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(RecipeTransferNetwork::payloads);
    }

    private static void payloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToServer(CraftRecipePayload.TYPE, CraftRecipePayload.STREAM_CODEC,
                DirectCraftingNetwork::craft);
        event.registrar("2").optional().playToServer(FillRecipePayload.TYPE, FillRecipePayload.STREAM_CODEC,
                RecipeTransferNetwork::fill);
        event.registrar("2").optional().playToServer(FillStationRecipePayload.TYPE, FillStationRecipePayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player && net.neoforged.fml.ModList.get().isLoaded("vstorage")) {
                        try {
                            nexi.compat.vstorage.StationTransfer.fill(player, payload);
                        } catch (RuntimeException exception) {
                            Nexi.LOGGER.warn("NEXI could not fill embedded station recipe {}", payload.request().recipe(), exception);
                            report(player, Status.UNSUPPORTED_RECIPE);
                        }
                    }
                });
    }

    private static void fill(FillRecipePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        var menu = player.containerMenu;
        if (!player.isAlive() || player.isSpectator() || menu.containerId != payload.containerId()
                || menu.getStateId() != payload.stateId() || !menu.stillValid(player)) {
            report(player, Status.STALE_MENU);
            return;
        }
        if (payload.output().isEmpty() || payload.outputCount() < 1
                || payload.outputCount() > payload.output().getMaxStackSize()) {
            report(player, Status.OUTPUT_MISMATCH);
            return;
        }
        var manager = player.level().getServer().getRecipeManager();
        var holder = manager.byKey(ResourceKey.create(Registries.RECIPE, payload.recipe())).orElse(null);
        if (holder == null) {
            report(player, Status.UNSUPPORTED_RECIPE);
            return;
        }
        if (holder.value() instanceof CraftingRecipe && player.level().getGameRules().get(GameRules.LIMITED_CRAFTING)
                && !player.getRecipeBook().contains(holder.id())) {
            report(player, Status.RECIPE_LOCKED);
            return;
        }
        CraftingTransfer.Prepared prepared;
        try {
            prepared = CraftingTransfer.prepare(player, holder.value(), payload.output().toStack(payload.outputCount()),
                    payload.requestedSets());
        } catch (RuntimeException exception) {
            // Ingredient extensions can fail during simulation. No slot has changed at this point.
            Nexi.LOGGER.warn("NEXI could not plan recipe {}", payload.recipe(), exception);
            report(player, Status.UNSUPPORTED_RECIPE);
            return;
        }
        if (prepared.status() != Status.READY) {
            report(player, prepared.status());
            return;
        }
        var workstation = WorkstationTransfers.handler(menu);
        RecipeHolder<?> actual = menu instanceof AbstractCraftingMenu craftingMenu
                ? manager.getRecipeFor(RecipeType.CRAFTING,
                        prepared.input(craftingMenu.getGridWidth(), craftingMenu.getGridHeight()), player.level()).orElse(null) : null;
        if (workstation != null ? !workstation.matches(player, menu, holder, prepared)
                : actual == null || !actual.id().equals(holder.id())) {
            // Player inventory recomputes its result without a recipe hint. A second recipe accepting the
            // same grid must not turn a selected recipe into a different craft, even with similar outputs.
            report(player, Status.OUTPUT_MISMATCH);
            return;
        }
        for (int index = 0; index < prepared.slots().size(); index++) {
            if (!ItemStack.matches(prepared.slots().get(index).getItem(), prepared.before().get(index))) {
                report(player, Status.STALE_MENU);
                return;
            }
        }
        // Only server-owned main-inventory and grid snapshots are written; result/cursor/equipment stay
        // outside the plan. No result is taken, so vanilla retains remainder, durability and crafting hooks.
        if (menu instanceof CraftingMenu table) {
            table.beginPlacingRecipe();
        }
        try {
            if (workstation != null) {
                if (!WorkstationTransfers.apply(player, menu, holder, prepared)) {
                    report(player, Status.OUTPUT_MISMATCH);
                    return;
                }
            } else {
                for (int index = 0; index < prepared.slots().size(); index++) {
                    if (!ItemStack.matches(prepared.before().get(index), prepared.after().get(index))) {
                        prepared.slots().get(index).set(prepared.after().get(index).copy());
                    }
                }
            }
        } finally {
            if (menu instanceof CraftingMenu table) {
                table.finishPlacingRecipe(player.level(), new RecipeHolder<>(holder.id(), (CraftingRecipe) holder.value()));
            }
            player.getInventory().setChanged();
            menu.broadcastChanges();
        }
        player.resetLastActionTime();
        player.sendSystemMessage(Component.translatable("transfer.nexi.filled"), true);
    }

    private static void report(ServerPlayer player, Status status) {
        player.sendSystemMessage(Component.translatable(status.translationKey()), true);
    }
}
