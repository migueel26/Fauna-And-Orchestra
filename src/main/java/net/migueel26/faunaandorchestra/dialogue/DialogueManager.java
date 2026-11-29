package net.migueel26.faunaandorchestra.dialogue;

import net.migueel26.faunaandorchestra.entity.custom.TalkableEntity;
import net.migueel26.faunaandorchestra.networking.EndDialogueS2CPayload;
import net.migueel26.faunaandorchestra.networking.StartDialogueS2CPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side owner of every conversation: one active conversation per player.
 * The client only draws what this sends, one line at a time.
 */
public final class DialogueManager {
    /** Length of a line's animation, in animation steps (not ticks). */
    public static final int ANIMATION_LENGTH = 260;
    /** Length of the slide in / slide out, in animation steps. */
    public static final int TRANSITION_LENGTH = 40;
    /** Step where the last line starts sliding out. Lines before it are replaced at this point instead. */
    public static final int HIDE_START = ANIMATION_LENGTH - TRANSITION_LENGTH;
    /** Animation steps per tick (20 ticks/s): 2 = 40 steps/s. The old per-frame system was 1 step per frame (60 steps/s at 60 FPS = 3). */
    public static final int ANIMATION_SPEED = 2;
    public static final double MAX_DISTANCE = 16.0;
    public static final int NO_SPEAKER = -1;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private static final class Session {
        @Nullable
        private final Entity speaker;
        private final List<DialogueLine> lines;
        private int index;
        private int lineEndTick;

        private Session(@Nullable Entity speaker, List<DialogueLine> lines) {
            this.speaker = speaker;
            this.lines = lines;
        }

        int speakerId() {
            return speaker == null ? NO_SPEAKER : speaker.getId();
        }

        boolean isLastLine() {
            return index == lines.size() - 1;
        }
    }

    private DialogueManager() {
    }

    /** Ticks a line stays on screen. The last one also slides out. */
    public static int lineTicks(boolean lastLine) {
        int steps = lastLine ? ANIMATION_LENGTH : HIDE_START;
        return (steps + ANIMATION_SPEED - 1) / ANIMATION_SPEED;
    }

    /** The entity talks to the player: picks its conversation and shows it. */
    public static void talk(ServerPlayer player, TalkableEntity talkable) {
        List<DialogueLine> lines = talkable.chooseDialogue(player).lines().stream()
                .map(text -> DialogueLine.of(talkable, text))
                .toList();
        start(player, (Entity) talkable, lines);
    }

    /** Shows a single line with a custom layout (e.g. the Ringtails' prize). */
    public static void start(ServerPlayer player, @Nullable Entity speaker, DialogueLine line) {
        start(player, speaker, List.of(line));
    }

    /** Shows the lines to the player, replacing whatever they were reading. */
    public static void start(ServerPlayer player, @Nullable Entity speaker, List<DialogueLine> lines) {
        if (lines.isEmpty()) return;

        Session session = new Session(speaker, lines);
        SESSIONS.put(player.getUUID(), session);
        showLine(player, session, 0);
    }

    private static void showLine(ServerPlayer player, Session session, int index) {
        session.index = index;
        session.lineEndTick = player.server.getTickCount() + lineTicks(session.isLastLine());
        PacketDistributor.sendToPlayer(player, new StartDialogueS2CPayload(
                session.speakerId(), session.lines.get(index), index, session.lines.size()));
    }

    public static boolean isTalking(ServerPlayer player, Entity speaker) {
        Session session = SESSIONS.get(player.getUUID());
        return session != null && session.speaker == speaker;
    }

    public static boolean isTalking(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    /** The player pressed the advance key with the line fully written. */
    public static void advance(ServerPlayer player, int speakerId) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null || session.speakerId() != speakerId) return;

        if (session.isLastLine()) {
            // The client is already sliding the box out
            SESSIONS.remove(player.getUUID());
        } else {
            showLine(player, session, session.index + 1);
        }
    }

    /** Ends the player's conversation early and hides it. */
    public static void end(ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            PacketDistributor.sendToPlayer(player, new EndDialogueS2CPayload(session.speakerId()));
        }
    }

    /** Ends every conversation this entity is having (e.g. its situation changed). */
    public static void endAll(Entity speaker) {
        MinecraftServer server = speaker.getServer();
        if (server == null) return;

        Iterator<Map.Entry<UUID, Session>> iterator = SESSIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Session> entry = iterator.next();
            if (entry.getValue().speaker == speaker) {
                iterator.remove();
                ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
                if (player != null) {
                    PacketDistributor.sendToPlayer(player, new EndDialogueS2CPayload(speaker.getId()));
                }
            }
        }
    }

    public static void tick(ServerPlayer player) {
        Session session = SESSIONS.get(player.getUUID());
        if (session == null) return;

        Entity speaker = session.speaker;
        if (speaker != null && (!speaker.isAlive()
                || speaker.level() != player.level()
                || speaker.distanceToSqr(player) > MAX_DISTANCE * MAX_DISTANCE)) {
            end(player);
            return;
        }

        if (player.server.getTickCount() >= session.lineEndTick) {
            if (session.isLastLine()) {
                // The client hides it on its own when the time is up
                SESSIONS.remove(player.getUUID());
            } else {
                showLine(player, session, session.index + 1);
            }
        }
    }

    public static void remove(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
    }

    public static void clear() {
        SESSIONS.clear();
    }
}
