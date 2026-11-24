package net.migueel26.faunaandorchestra.dialogue;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** An icon drawn next to the dialogue box. Coordinates use the dialogue box layout. */
public record DialogueIcon(ResourceLocation texture, int x, int y, int width, int height) {
    public static final StreamCodec<ByteBuf, DialogueIcon> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, DialogueIcon::texture,
            ByteBufCodecs.VAR_INT, DialogueIcon::x,
            ByteBufCodecs.VAR_INT, DialogueIcon::y,
            ByteBufCodecs.VAR_INT, DialogueIcon::width,
            ByteBufCodecs.VAR_INT, DialogueIcon::height,
            DialogueIcon::new
    );
}
