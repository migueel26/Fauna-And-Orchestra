package net.migueel26.faunaandorchestra.entity.custom;

import net.migueel26.faunaandorchestra.dialogue.Conversation;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import oshi.util.tuples.Pair;

public interface TalkableEntity {
    ResourceLocation getIcon();
    Pair<Integer, Integer> getIconSize();
    Pair<Integer, Integer> getIconLocation();
    default int getTextBoxOffset() {
        return 0;
    }
    default boolean hasThreeLines() {
        return false;
    }

    /**
     * Server side. Picks what this entity says to the player, e.g.
     * {@code Conversation.of(Component.translatable(RESOURCE + "0"))}.
     * End a line with " #" for an animated laugh.
     */
    Conversation chooseDialogue(ServerPlayer player);

    /**
     * Server side. Whether this entity talks on its own when the player comes close
     * (see {@link DialogueManager#GREETING_RANGE}). Clicking still works as usual.
     */
    default boolean greetWhenNearby(ServerPlayer player) {
        return false;
    }

    /** Server side. Starts a conversation unless the player is already talking to this entity. */
    default boolean talkTo(ServerPlayer player) {
        if (DialogueManager.isTalking(player, (Entity) this)) return false;

        DialogueManager.talk(player, this, false);
        return true;
    }

    /** For mobInteract: talks on the server, and just swings the arm on the client. */
    default InteractionResult interactAndTalk(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            return talkTo(serverPlayer) ? InteractionResult.SUCCESS : InteractionResult.FAIL;
        }
        return InteractionResult.SUCCESS;
    }
}
