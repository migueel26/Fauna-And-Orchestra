package net.migueel26.faunaandorchestra.screen.custom;

import net.migueel26.faunaandorchestra.dialogue.DialogueIcon;
import net.migueel26.faunaandorchestra.dialogue.DialogueLine;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.migueel26.faunaandorchestra.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Style;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Client-side holder of the dialogue currently on screen.
 * The server decides what is said and when (see {@link DialogueManager}); this only animates it,
 * once per client tick.
 */
public final class ClientDialogueState {
    public static final int HIDE_START = DialogueManager.ANIMATION_LENGTH - DialogueScreen.TRANSITION_DURATION;
    public static final int END_TIME = DialogueManager.ANIMATION_LENGTH;

    private static final String LAUGH_MARK = "#";

    @Nullable
    private static ActiveDialogue current;

    private ClientDialogueState() {
    }

    @Nullable
    public static ActiveDialogue getCurrent() {
        return current;
    }

    /** Sent by the server. Replaces whatever is on screen. */
    public static void start(int speakerId, DialogueLine line) {
        current = new ActiveDialogue(speakerId, line);
    }

    /** Sent by the server when a dialogue ends early. */
    public static void end(int speakerId) {
        if (current != null && current.speakerId == speakerId) {
            current = null;
        }
    }

    public static void clear() {
        current = null;
    }

    public static void tick(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.level == null) {
            clear();
            return;
        }
        if (minecraft.isPaused() || current == null) return;

        current.tick(player);

        if (current.getTimer() > END_TIME) {
            current = null;
        }
    }

    public static final class ActiveDialogue {
        private final int speakerId;
        private final DialogueLine line;
        private final String body;
        private final Style style;
        private final boolean laugh;
        private int timer = 1;

        private ActiveDialogue(int speakerId, DialogueLine line) {
            this.speakerId = speakerId;
            this.line = line;
            this.style = line.text().getStyle();

            // A trailing "#" means the speaker laughs (animated) after the text
            String fullText = line.text().getString();
            if (fullText.endsWith(LAUGH_MARK)) {
                this.body = fullText.substring(0, Math.max(0, fullText.length() - 2));
                this.laugh = true;
            } else {
                this.body = fullText;
                this.laugh = false;
            }
        }

        void tick(LocalPlayer player) {
            int previous = timer;
            this.timer += DialogueManager.ANIMATION_SPEED;
            playSounds(player, previous);
        }

        private void playSounds(LocalPlayer player, int previous) {
            int typingEnd = body.length() * 2;
            if (previous < typingEnd) {
                player.playSound(ModSounds.DIALOGUE.get(), 0.5F, player.getRandom().nextFloat());
            }
            if (laugh && timer >= typingEnd) {
                int laughTime = timer - typingEnd;
                int previousLaughTime = previous - typingEnd;
                // Once per step of 20, even if the timer jumps over the exact value
                boolean newLetter = previousLaughTime < 0 || laughTime / 20 != previousLaughTime / 20;
                if (newLetter && laughTime / 20 <= DialogueScreen.laughText().length()) {
                    player.playSound(ModSounds.DIALOGUE.get(), 0.5F, player.getRandom().nextFloat());
                }
            }
        }

        public int getSpeakerId() {
            return speakerId;
        }

        public List<DialogueIcon> getIcons() {
            return line.icons();
        }

        public int getTextXShift() {
            return line.textXShift();
        }

        public int getTextYShift() {
            return line.textYShift();
        }

        public int getTextWidth() {
            return line.textWidth();
        }

        public String getBody() {
            return body;
        }

        /** Style of the whole text (e.g. obfuscated for the Wise Tree). */
        public Style getStyle() {
            return style;
        }

        public boolean hasLaugh() {
            return laugh;
        }

        /** Timer between ticks, in animation steps. */
        public float getTime(float partialTick) {
            return timer + partialTick * DialogueManager.ANIMATION_SPEED;
        }

        public int getTimer() {
            return timer;
        }
    }
}
