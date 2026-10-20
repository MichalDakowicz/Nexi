package nexi.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.Nexi;

/** Server-owned completed result, with an empty recipe string when its exact recipe is unknown. */
public record CraftHistoryPayload(ItemResource output, String recipe) implements CustomPacketPayload {
    public static final Type<CraftHistoryPayload> TYPE = new Type<>(Nexi.id("craft_history"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CraftHistoryPayload> STREAM_CODEC = StreamCodec.composite(
            ItemResource.STREAM_CODEC, CraftHistoryPayload::output,
            ByteBufCodecs.STRING_UTF8, CraftHistoryPayload::recipe,
            CraftHistoryPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
