package net.migueel26.faunaandorchestra.screen.custom;

import net.migueel26.faunaandorchestra.dialogue.DialogueIcon;
import net.migueel26.faunaandorchestra.dialogue.DialogueLine;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.migueel26.faunaandorchestra.networking.AdvanceDialogueC2SPayload;
import net.migueel26.faunaandorchestra.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Client-side holder of the dialogue line currently on screen.
 * The server decides what is said and when (see {@link DialogueManager}); this only animates it,
 * once per client tick.
 */
public final class ClientDialogueState {
    public static final int HIDE_START = DialogueManager.HIDE_START;
    public static final int END_TIME = DialogueManager.ANIMATION_LENGTH;
    /** Animation steps per letter while typing. */
    public static final int STEPS_PER_LETTER = 2;

    private static final String LAUGH_MARK = "#";

    @Nullable
    private static ActiveDialogue current;

    private ClientDialogueState() {
    }

    @Nullable
    public static ActiveDialogue getCurrent() {
        return current;
    }

    /** Sent by the server: line {@code index} of a conversation with {@code count} lines. Replaces whatever is on screen. */
    public static void start(int speakerId, DialogueLine line, int index, int count) {
        current = new ActiveDialogue(speakerId, line, index, count);
    }

    /** Sent by the server when a conversation ends early. */
    public static void end(int speakerId) {
        if (current != null && current.speakerId == speakerId) {
            current = null;
        }
    }

    public static void clear() {
        current = null;
    }

    /**
     * The advance key: the first press writes the whole line at once,
     * the next one moves on to the next line (or closes the box on the last one).
     */
    public static void onAdvancePressed() {
        ActiveDialogue dialogue = current;
        if (dialogue == null || dialogue.advanceRequested) return;

        if (!dialogue.isTextComplete()) {
            dialogue.revealText();
            return;
        }

        dialogue.advanceRequested = true;
        if (dialogue.isLastLine()) {
            dialogue.startHiding();
        }
        PacketDistributor.sendToServer(new AdvanceDialogueC2SPayload(dialogue.speakerId));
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
        private final int index;
        private final int count;
        private final String body;
        private final Style style;
        private final boolean laugh;
        /** Animation steps: drives the slide in / out. */
        private int timer = 1;
        /** Added to the timer for the text, so the advance key can finish writing it early. */
        private int textBoost = 0;
        private boolean advanceRequested = false;
        /** Lines the whole text takes once wrapped. Measured on the first frame. */
        private int lineCount = -1;

        private ActiveDialogue(int speakerId, DialogueLine line, int index, int count) {
            this.speakerId = speakerId;
            this.line = line;
            this.index = index;
            this.count = count;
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
            int previousText = getTextTimer();
            this.timer += DialogueManager.ANIMATION_SPEED;
            if (!isLastLine()) {
                // Stays up until the server sends the next line
                this.timer = Math.min(timer, HIDE_START - 1);
            }
            playSounds(player, previousText);
        }

        private void playSounds(LocalPlayer player, int previousText) {
            int textTimer = getTextTimer();
            int typingEnd = getTypingEnd();
            if (previousText < typingEnd && textTimer > previousText) {
                player.playSound(ModSounds.DIALOGUE.get(), 0.5F, player.getRandom().nextFloat());
            }
            if (laugh && textTimer >= typingEnd) {
                int laughTime = textTimer - typingEnd;
                int previousLaughTime = previousText - typingEnd;
                // Once per step of 20, even if the timer jumps over the exact value
                boolean newLetter = previousLaughTime < 0 || laughTime / 20 != previousLaughTime / 20;
                if (newLetter && laughTime / 20 <= DialogueScreen.laughText().length()) {
                    player.playSound(ModSounds.DIALOGUE.get(), 0.5F, player.getRandom().nextFloat());
                }
            }
        }

        boolean isTextComplete() {
            return getTextTimer() >= getTypingEnd();
        }

        void revealText() {
            this.textBoost = Math.max(textBoost, getTypingEnd() - timer);
        }

        void startHiding() {
            this.timer = Math.max(timer, HIDE_START);
        }

        public int getTypingEnd() {
            return body.length() * STEPS_PER_LETTER;
        }

        public int getTextTimer() {
            return timer + textBoost;
        }

        /** The box slides in only with the first line of a conversation. */
        public boolean isFirstLine() {
            return index == 0;
        }

        /** The box slides out only after the last line of a conversation. */
        public boolean isLastLine() {
            return index == count - 1;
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

        /** Measured on the whole text, so it doesn't move while it is being typed. */
        public int getLineCount(Font font) {
            if (lineCount < 0) {
                lineCount = font.split(FormattedText.of(body, style), line.textWidth()).size();
            }
            return lineCount;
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
            float time = timer + partialTick * DialogueManager.ANIMATION_SPEED;
            return isLastLine() ? time : Math.min(time, HIDE_START - 1);
        }

        public int getTimer() {
            return timer;
        }
    }
}
