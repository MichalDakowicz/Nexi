package nexi.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.transfer.item.ItemResource;
import nexi.Nexi;

/** Recipe identity and expected output are guards, never client-supplied inventory contents. */
public record FillRecipePayload(int containerId, int stateId, Identifier recipe, ItemResource output, int outputCount,
        int requestedSets)
        implements CustomPacketPayload {
    public static final Type<FillRecipePayload> TYPE = new Type<>(Nexi.id("fill_recipe"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FillRecipePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FillRecipePayload::containerId,
            ByteBufCodecs.VAR_INT, FillRecipePayload::stateId,
            Identifier.STREAM_CODEC, FillRecipePayload::recipe,
            ItemResource.STREAM_CODEC, FillRecipePayload::output,
            ByteBufCodecs.VAR_INT, FillRecipePayload::outputCount,
            ByteBufCodecs.VAR_INT, FillRecipePayload::requestedSets,
            FillRecipePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
