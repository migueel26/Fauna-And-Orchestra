package net.migueel26.faunaandorchestra.networking;

import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** The player pressed the advance key once the line was fully written. */
public record AdvanceDialogueC2SPayload(int speakerId) implements CustomPacketPayload {
    private AdvanceDialogueC2SPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt());
    }

    public static final CustomPacketPayload.Type<AdvanceDialogueC2SPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "advance_dialogue_payload"));

    public static final StreamCodec<FriendlyByteBuf, AdvanceDialogueC2SPayload> STREAM_CODEC = CustomPacketPayload.codec(
            AdvanceDialogueC2SPayload::write, AdvanceDialogueC2SPayload::new
    );

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(speakerId);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
