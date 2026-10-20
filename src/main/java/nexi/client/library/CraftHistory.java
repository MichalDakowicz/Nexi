package nexi.client.library;

import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nexi.client.recipe.RecipeCatalog;
import nexi.network.CraftHistoryPayload;
import nexi.Nexi;

public final class CraftHistory {
    private CraftHistory() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(CraftHistory::payloads);
        NeoForge.EVENT_BUS.addListener(CraftHistory::tick);
    }

    private static void payloads(RegisterClientPayloadHandlersEvent event) {
        event.register(CraftHistoryPayload.TYPE, (payload, context) -> {
            var client = Minecraft.getInstance();
            // Ignore queued work from a disconnected world, including a fast switch to another server.
            if (client.level == null || client.getConnection() == null
                    || client.getConnection().getConnection() != context.connection()
                    || client.player != context.player()) return;
            var stack = payload.output().toStack(1);
            if (stack.isEmpty()) return;
            String recipe = payload.recipe().isEmpty() ? null : payload.recipe() + "/0";
            try {
                var holder = recipe == null ? null : RecipeCatalog.transferRecipe(recipe);
                if (holder != null) {
                    for (int index = 0; index < holder.value().display().size(); index++) {
                        String candidate = payload.recipe() + "/" + index;
                        if (RecipeCatalog.bookmark(candidate, stack) != null) { recipe = candidate; break; }
                    }
                }
            } catch (RuntimeException exception) {
                // A broken custom display cannot turn an observational history packet into a disconnect.
                Nexi.LOGGER.warn("NEXI could not resolve completed recipe {}", payload.recipe(), exception);
            }
            SavedItems.crafted(stack, recipe);
        });
    }

    private static void tick(ClientTickEvent.Post event) { SavedItems.tickHistory(); }
}
