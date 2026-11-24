package net.migueel26.faunaandorchestra.networking;

import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record EndDialogueS2CPayload(int speakerId) implements CustomPacketPayload {
    private EndDialogueS2CPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt());
    }

    public static final CustomPacketPayload.Type<EndDialogueS2CPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "end_dialogue_payload"));

    public static final StreamCodec<FriendlyByteBuf, EndDialogueS2CPayload> STREAM_CODEC = CustomPacketPayload.codec(
            EndDialogueS2CPayload::write, EndDialogueS2CPayload::new
    );

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(speakerId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
