package nexi.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nexi.Nexi;

/** Separate optional capability: old fill-only servers never receive a crafting request. */
public record CraftRecipePayload(FillRecipePayload request, boolean all, boolean cursor) implements CustomPacketPayload {
    public static final Type<CraftRecipePayload> TYPE = new Type<>(Nexi.id("craft_recipe"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CraftRecipePayload> STREAM_CODEC = StreamCodec.composite(
            FillRecipePayload.STREAM_CODEC, CraftRecipePayload::request,
            ByteBufCodecs.BOOL, CraftRecipePayload::all,
            ByteBufCodecs.BOOL, CraftRecipePayload::cursor,
            CraftRecipePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
