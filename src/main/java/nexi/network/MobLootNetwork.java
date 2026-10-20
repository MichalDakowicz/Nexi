package nexi.network;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import nexi.Nexi;
import nexi.core.recipe.MobLootSummary;

/** Reads the server's resolved entity loot tables, including datapack replacements and table references. */
public final class MobLootNetwork {
    private static final Gson JSON = new Gson();
    private MobLootNetwork() {}
    public static void register(IEventBus bus) {
        bus.addListener(MobLootNetwork::payloads);
        NeoForge.EVENT_BUS.addListener(MobLootNetwork::sync);
    }
    private static void payloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(MobLootPayload.TYPE, MobLootPayload.STREAM_CODEC);
    }
    private static void sync(OnDatapackSyncEvent event) {
        var players = event.getRelevantPlayers().filter(player -> player.connection.hasChannel(MobLootPayload.TYPE)).toList();
        if (players.isEmpty()) return;
        var registries = event.getPlayerList().getServer().reloadableRegistries();
        var ops = registries.lookup().createSerializationContext(JsonOps.INSTANCE);
        Map<String, JsonElement> cache = new HashMap<>();
        java.util.function.Function<String, JsonElement> table = id -> cache.computeIfAbsent(id, key -> {
            var loot = registries.getLootTable(ResourceKey.create(Registries.LOOT_TABLE, Identifier.parse(key)));
            return LootTable.DIRECT_CODEC.encodeStart(ops, loot).result().orElse(com.google.gson.JsonNull.INSTANCE);
        });
        List<MobLootPayload> batches = new ArrayList<>();
        batches.add(new MobLootPayload(true, false, "", ""));
        for (var entity : BuiltInRegistries.ENTITY_TYPE) entity.getDefaultLootTable().ifPresent(key -> {
            try {
                var drops = MobLootSummary.read(table.apply(key.identifier().toString()), table);
                String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity).toString();
                // Even heavily modified loot stays below the native payload limit. Each item keeps its
                // conditions and functions; no simulated kill can accidentally award items or run hooks.
                for (int start = 0; start < drops.size();) {
                    int end = Math.min(start + 16, drops.size());
                    String json = JSON.toJson(drops.subList(start, end));
                    while (json.length() > 60000 && end > start + 1) json = JSON.toJson(drops.subList(start, --end));
                    if (json.length() <= 60000 && id.length() <= 256) batches.add(new MobLootPayload(false, false, id, json));
                    else Nexi.LOGGER.warn("NEXI entity loot summary exceeded packet limits for {}", id);
                    start = end;
                }
            } catch (RuntimeException exception) { Nexi.LOGGER.warn("NEXI could not summarize entity loot {}", key.identifier(), exception); }
        });
        batches.add(new MobLootPayload(false, true, "", ""));
        for (var player : players) for (var batch : batches) PacketDistributor.sendToPlayer(player, batch);
    }
}
