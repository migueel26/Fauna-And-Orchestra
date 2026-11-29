package net.migueel26.faunaandorchestra.dialogue;

import net.migueel26.faunaandorchestra.entity.custom.TalkableEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import oshi.util.tuples.Pair;

import java.util.List;

/**
 * What a dialogue box shows: the text (translated on the client) and its layout.
 * A text ending in " #" is followed by an animated laugh.
 * The client moves the text up on its own when it takes more than two lines;
 * {@code textYShift} is only an extra, manual offset.
 */
public record DialogueLine(Component text, List<DialogueIcon> icons, int textXShift, int textYShift, int textWidth) {
    public static final int DEFAULT_TEXT_WIDTH = 160;

    public static final StreamCodec<RegistryFriendlyByteBuf, DialogueLine> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.STREAM_CODEC, DialogueLine::text,
            DialogueIcon.STREAM_CODEC.apply(ByteBufCodecs.list()), DialogueLine::icons,
            ByteBufCodecs.INT, DialogueLine::textXShift,
            ByteBufCodecs.INT, DialogueLine::textYShift,
            ByteBufCodecs.VAR_INT, DialogueLine::textWidth,
            DialogueLine::new
    );

    /** Layout taken from the entity's icon and text box settings. */
    public static DialogueLine of(TalkableEntity talkable, Component text) {
        Pair<Integer, Integer> size = talkable.getIconSize();
        Pair<Integer, Integer> location = talkable.getIconLocation();
        return new DialogueLine(
                text,
                List.of(new DialogueIcon(talkable.getIcon(), location.getA(), location.getB(), size.getA(), size.getB())),
                talkable.getTextBoxOffset(),
                0,
                DEFAULT_TEXT_WIDTH - talkable.getTextBoxOffset()
        );
    }
}
