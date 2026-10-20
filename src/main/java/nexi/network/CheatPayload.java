package nexi.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import nexi.Nexi;

/** Expected cursor and menu revision prevent a delayed delete/create from targeting a newer gesture. */
public record CheatPayload(int containerId, int stateId, int destination, ItemStack stack, ItemStack cursor) implements CustomPacketPayload {
    public static final Type<CheatPayload> TYPE = new Type<>(Nexi.id("cheat_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CheatPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, CheatPayload::containerId, ByteBufCodecs.VAR_INT, CheatPayload::stateId,
            ByteBufCodecs.VAR_INT, CheatPayload::destination, ItemStack.OPTIONAL_STREAM_CODEC, CheatPayload::stack,
            ItemStack.OPTIONAL_STREAM_CODEC, CheatPayload::cursor, CheatPayload::new);
    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
