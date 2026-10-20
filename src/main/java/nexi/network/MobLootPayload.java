package nexi.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nexi.Nexi;

/** Bounded observational batches; reset and completion delimit an atomic server loot snapshot. */
public record MobLootPayload(boolean reset, boolean complete, String entity, String json) implements CustomPacketPayload {
    public static final Type<MobLootPayload> TYPE = new Type<>(Nexi.id("mob_loot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MobLootPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, MobLootPayload::reset, ByteBufCodecs.BOOL, MobLootPayload::complete,
            ByteBufCodecs.stringUtf8(256), MobLootPayload::entity,
            ByteBufCodecs.stringUtf8(65536), MobLootPayload::json, MobLootPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
