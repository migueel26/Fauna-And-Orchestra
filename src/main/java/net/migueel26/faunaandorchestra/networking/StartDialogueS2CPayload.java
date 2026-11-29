package net.migueel26.faunaandorchestra.networking;

import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.migueel26.faunaandorchestra.dialogue.DialogueLine;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Shows one line of a conversation. {@code index} and {@code count} tell the client whether to slide the box in or out. */
public record StartDialogueS2CPayload(int speakerId, DialogueLine line, int index, int count) implements CustomPacketPayload {
    private StartDialogueS2CPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readVarInt(), DialogueLine.STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt());
    }

    public static final CustomPacketPayload.Type<StartDialogueS2CPayload> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "start_dialogue_payload"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StartDialogueS2CPayload> STREAM_CODEC = CustomPacketPayload.codec(
            StartDialogueS2CPayload::write, StartDialogueS2CPayload::new
    );

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(speakerId);
        DialogueLine.STREAM_CODEC.encode(buf, line);
        buf.writeVarInt(index);
        buf.writeVarInt(count);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
