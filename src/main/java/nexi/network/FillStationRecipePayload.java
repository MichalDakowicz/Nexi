package nexi.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nexi.Nexi;

/** Host menu guards plus selected inline workstation; no client-provided inventory contents. */
public record FillStationRecipePayload(FillRecipePayload request, long stationPos) implements CustomPacketPayload {
    public static final Type<FillStationRecipePayload> TYPE = new Type<>(Nexi.id("fill_station_recipe"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FillStationRecipePayload> STREAM_CODEC = StreamCodec.composite(
            FillRecipePayload.STREAM_CODEC, FillStationRecipePayload::request,
            ByteBufCodecs.LONG, FillStationRecipePayload::stationPos, FillStationRecipePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
