package net.migueel26.faunaandorchestra.networking;

import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record RateCorneliusSongC2SPayload(UUID corneliusUUID, int rating) implements CustomPacketPayload {
    private RateCorneliusSongC2SPayload(FriendlyByteBuf buf) {
        this(buf.readUUID(), buf.readVarInt());
    }

    public static final CustomPacketPayload.Type<RateCorneliusSongC2SPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "rate_cornelius_song_payloadc2s"));

    public static final StreamCodec<FriendlyByteBuf, RateCorneliusSongC2SPayload> STREAM_CODEC = CustomPacketPayload.codec(
            RateCorneliusSongC2SPayload::write, RateCorneliusSongC2SPayload::new
    );

    private void write(FriendlyByteBuf buf) {
        buf.writeUUID(corneliusUUID);
        buf.writeVarInt(rating);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
