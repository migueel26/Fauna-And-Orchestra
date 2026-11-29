package net.migueel26.faunaandorchestra.screen.custom;

import net.migueel26.faunaandorchestra.FaunaAndOrchestra;
import net.migueel26.faunaandorchestra.dialogue.DialogueIcon;
import net.migueel26.faunaandorchestra.dialogue.DialogueLine;
import net.migueel26.faunaandorchestra.dialogue.DialogueManager;
import net.migueel26.faunaandorchestra.entity.custom.Orion;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the dialogue held by {@link ClientDialogueState}. It only renders: timers, sounds
 * and the dialogue lifecycle are handled every client tick by {@link ClientDialogueState#tick}.
 */
public class DialogueScreen {
    public static final ResourceLocation BACKGROUND = ResourceLocation.fromNamespaceAndPath(FaunaAndOrchestra.MOD_ID, "textures/gui/entity/dialogue.png");
    public static final int DEFAULT_OFFSET = 80;
    public static final int DEFAULT_BACKGROUND_Y = 160;
    public static final int DEFAULT_BACKGROUND_X = 100;
    public static final int BACKGROUND_WIDTH = 223;
    public static final int BACKGROUND_HEIGHT = 40;
    public static final int DEFAULT_TEXT_Y = 172;
    public static final int TRANSITION_DURATION = DialogueManager.TRANSITION_LENGTH;
    public static final int DEFAULT_TEXT_X = 157;
    public static final int DEFAULT_TEXT_WIDTH = DialogueLine.DEFAULT_TEXT_WIDTH;
    public static final int LAUGH_X = 260;
    // The text moves up this much for every line beyond the second, so it stays centered in the box.
    public static final int EXTRA_LINE_SHIFT = -5;
    // SCALING
    public static final double M =  30.0/53.0;
    public static final double N = -12810.0/53.0;
    public static final double My = 245.0/251.0;
    public static final double Ny = -58800.0/251.0;

    public static final LayeredDraw.Layer OVERLAY = DialogueScreen::renderOverlay;

    public static void renderOverlay(GuiGraphics guiGraphics, DeltaTracker tracker) {
        ClientDialogueState.ActiveDialogue dialogue = ClientDialogueState.getCurrent();
        if (dialogue == null) return;

        Minecraft minecraft = Minecraft.getInstance();
        // Interpolated time so the animation stays smooth between ticks
        float time = dialogue.getTime(tracker.getGameTimeDeltaPartialTick(false));
        // The text has its own timer: the advance key can finish writing it early
        int textTimer = (int) time + dialogue.getTextTimer() - dialogue.getTimer();
        int currOffset = slideOffset(time, dialogue.isFirstLine(), dialogue.isLastLine());
        int xOffset = xOffset(guiGraphics);
        int yOffset = yOffset(guiGraphics);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(0, 0, 1);

        guiGraphics.blit(BACKGROUND, DEFAULT_BACKGROUND_X + xOffset, DEFAULT_BACKGROUND_Y + DEFAULT_OFFSET - currOffset + yOffset, 0, 0, BACKGROUND_WIDTH, BACKGROUND_HEIGHT);

        for (DialogueIcon icon : dialogue.getIcons()) {
            guiGraphics.blit(icon.texture(), icon.x() + xOffset, icon.y() + DEFAULT_OFFSET - currOffset + yOffset, 0, 0, icon.width(), icon.height(), icon.width(), icon.height());
        }

        int textY = DEFAULT_TEXT_Y + DEFAULT_OFFSET - currOffset + yOffset;
        int linesShift = Math.max(0, dialogue.getLineCount(minecraft.font) - 2) * EXTRA_LINE_SHIFT;
        guiGraphics.drawWordWrap(minecraft.font, FormattedText.of(typewritify(dialogue.getBody(), textTimer), dialogue.getStyle()), DEFAULT_TEXT_X + dialogue.getTextXShift() + xOffset, textY + linesShift + dialogue.getTextYShift(), dialogue.getTextWidth(), 0xffffff);

        if (dialogue.hasLaugh() && textTimer >= dialogue.getTypingEnd()) {
            String laugh = laughText();
            int laughTime = textTimer - dialogue.getTypingEnd();
            String drawLaugh = laughTime < laugh.length() * 20 ? laugh.substring(0, laughTime / 20) : laugh;
            int laughY = (int) Math.round(textY + 9 + Math.sin(laughTime / 5) * 3);
            guiGraphics.drawString(minecraft.font, drawLaugh, LAUGH_X + xOffset, laughY, 0xffffff);
        }

        guiGraphics.pose().popPose();
    }

    // Reminder to change the laugh text in the future if needed per entity
    public static String laughText() {
        return Component.translatable(Orion.RESOURCE + "_laugh").getString();
    }

    /** Only the first line of a conversation slides in, and only the last one slides out. */
    private static int slideOffset(float time, boolean firstLine, boolean lastLine) {
        if (firstLine && time <= TRANSITION_DURATION + 1) {
            // Slide in (ease out)
            double progress = Math.clamp((time - 1) / TRANSITION_DURATION, 0.0, 1.0);
            return (int) Math.round(DEFAULT_OFFSET * (1 - Math.pow(1 - progress, 4)));
        }
        if (lastLine && time >= ClientDialogueState.HIDE_START) {
            // Slide out (ease in)
            double progress = Math.clamp((time - ClientDialogueState.HIDE_START) / TRANSITION_DURATION, 0.0, 1.0);
            return (int) Math.round(DEFAULT_OFFSET * (1 - Math.pow(progress, 4)));
        }
        return DEFAULT_OFFSET;
    }

    private static int xOffset(GuiGraphics guiGraphics) {
        return (int) Math.round(M * (double) guiGraphics.guiWidth() + N);
    }

    private static int yOffset(GuiGraphics guiGraphics) {
        return (int) Math.round(My * (double) guiGraphics.guiHeight() + Ny);
    }

    private static String typewritify(String fullText, int dialogueTimer) {
        int steps = ClientDialogueState.STEPS_PER_LETTER;
        return dialogueTimer < fullText.length() * steps ? fullText.substring(0, Math.max(0, dialogueTimer / steps)) : fullText;
    }
}
