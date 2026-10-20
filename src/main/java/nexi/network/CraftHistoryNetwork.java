package nexi.network;

import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractCraftingMenu;
import net.minecraft.world.inventory.RecipeCraftingHolder;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import net.minecraft.world.item.crafting.SmithingTrimRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.Nexi;

public final class CraftHistoryNetwork {
    private CraftHistoryNetwork() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(CraftHistoryNetwork::payloads);
        NeoForge.EVENT_BUS.addListener(CraftHistoryNetwork::crafted);
        NeoForge.EVENT_BUS.addListener(CraftHistoryNetwork::smelted);
    }

    private static void payloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(CraftHistoryPayload.TYPE, CraftHistoryPayload.STREAM_CODEC);
    }

    private static void crafted(PlayerEvent.ItemCraftedEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        String recipe = "";
        try {
            if (player.containerMenu instanceof AbstractCraftingMenu menu && !menu.getInputGridSlots().isEmpty()
                    && menu.getInputGridSlots().getFirst().container == event.getInventory()
                    && menu.getResultSlot().container instanceof RecipeCraftingHolder result
                    && result.getRecipeUsed() != null) {
                // The result container retains the actual selected recipe until awardUsedRecipes runs.
                // Re-querying the manager here can choose another recipe accepting the same ingredients.
                recipe = result.getRecipeUsed().id().identifier().toString();
            }
            send(player, event.getCrafting(), recipe);
        } catch (RuntimeException exception) {
            Nexi.LOGGER.warn("NEXI could not record a completed craft", exception);
        }
    }

    private static void smelted(PlayerEvent.ItemSmeltedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmountRemoved() > 0) {
            // Furnace recipe-use data has already been cleared by this hook. Never guess from the output.
            send(player, event.getSmelting(), "");
        }
    }

    /** The native award hook runs before station inputs shrink. Only proven native station recipes qualify. */
    public static void station(ServerPlayer player, RecipeHolder<?> holder, List<ItemStack> items) {
        if (!hasChannel(player)) return;
        try {
            ItemStack output = ItemStack.EMPTY;
            if (player.containerMenu.getClass() == StonecutterMenu.class && items.size() == 1
                    && holder.value().getClass() == StonecutterRecipe.class) {
                var recipe = (StonecutterRecipe) holder.value();
                var input = new SingleRecipeInput(items.getFirst());
                if (recipe.matches(input, player.level())) output = recipe.assemble(input);
            } else if (player.containerMenu.getClass() == SmithingMenu.class && items.size() == 3) {
                var input = new SmithingRecipeInput(items.get(0), items.get(1), items.get(2));
                if (holder.value().getClass() == SmithingTransformRecipe.class) {
                    var recipe = (SmithingTransformRecipe) holder.value();
                    if (recipe.matches(input, player.level())) output = recipe.assemble(input);
                } else if (holder.value().getClass() == SmithingTrimRecipe.class) {
                    var recipe = (SmithingTrimRecipe) holder.value();
                    if (recipe.matches(input, player.level())) output = recipe.assemble(input);
                }
            }
            send(player, output, holder.id().identifier().toString());
        } catch (RuntimeException exception) {
            // History is observational. A codec or custom item failure must never abort result taking.
            Nexi.LOGGER.warn("NEXI could not record a completed station recipe", exception);
        }
    }

    private static void send(ServerPlayer player, ItemStack output, String recipe) {
        if (output.isEmpty() || !hasChannel(player)) return;
        try {
            PacketDistributor.sendToPlayer(player, new CraftHistoryPayload(ItemResource.of(output), recipe));
        } catch (RuntimeException exception) {
            Nexi.LOGGER.warn("NEXI could not send craft history", exception);
        }
    }

    private static boolean hasChannel(ServerPlayer player) {
        // Native fake players may have no connection or no transport channel. History is observational:
        // probing negotiation must never interrupt result-taking hooks after an output has been moved.
        return player.connection != null && player.connection.getConnection().channel() != null
                && player.connection.hasChannel(CraftHistoryPayload.TYPE);
    }
}
