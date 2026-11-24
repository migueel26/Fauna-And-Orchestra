package net.migueel26.faunaandorchestra.entity.custom;

import net.migueel26.faunaandorchestra.dialogue.DialogueLine;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.minecraft.network.chat.Component;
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
     * Server side. Picks what this entity says to the player.
     * End the text with " #" for an animated laugh.
     */
    Component chooseDialogue(ServerPlayer player);

    /** Server side. Starts a dialogue unless the player is already talking to this entity. */
    default boolean talkTo(ServerPlayer player) {
        Entity self = (Entity) this;
        if (DialogueManager.isTalking(player, self)) return false;

        DialogueManager.start(player, self, DialogueLine.of(this, chooseDialogue(player)));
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
