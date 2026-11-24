package net.migueel26.faunaandorchestra.dialogue;

import net.migueel26.faunaandorchestra.networking.EndDialogueS2CPayload;
import net.migueel26.faunaandorchestra.networking.StartDialogueS2CPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Server-side owner of every conversation: one active dialogue per player.
 * The client only draws what this sends.
 */
public final class DialogueManager {
    /** Length of the animation, in animation steps (not ticks). */
    public static final int ANIMATION_LENGTH = 260;
    /** Animation steps per tick: 3 is the pace of one step per frame at 60 FPS (like the old system). */
    public static final int ANIMATION_SPEED = 2;
    /** Ticks a dialogue stays on screen. */
    public static final int DURATION = (ANIMATION_LENGTH + ANIMATION_SPEED - 1) / ANIMATION_SPEED;
    public static final double MAX_DISTANCE = 16.0;
    public static final int NO_SPEAKER = -1;

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private record Session(@Nullable Entity speaker, int endTick) {
        int speakerId() {
            return speaker == null ? NO_SPEAKER : speaker.getId();
        }
    }

    private DialogueManager() {
    }

    /** Shows the line to the player, replacing whatever they were reading. */
    public static void start(ServerPlayer player, @Nullable Entity speaker, DialogueLine line) {
        SESSIONS.put(player.getUUID(), new Session(speaker, player.server.getTickCount() + DURATION));
        PacketDistributor.sendToPlayer(player, new StartDialogueS2CPayload(speaker == null ? NO_SPEAKER : speaker.getId(), line));
    }

    public static boolean isTalking(ServerPlayer player, Entity speaker) {
        Session session = SESSIONS.get(player.getUUID());
        return session != null && session.speaker() == speaker;
    }

    public static boolean isTalking(ServerPlayer player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    /** Ends the player's dialogue early and hides it. */
    public static void end(ServerPlayer player) {
        Session session = SESSIONS.remove(player.getUUID());
        if (session != null) {
            PacketDistributor.sendToPlayer(player, new EndDialogueS2CPayload(session.speakerId()));
        }
    }

    /** Ends every dialogue this entity is having (e.g. its situation changed). */
    public static void endAll(Entity speaker) {
        MinecraftServer server = speaker.getServer();
        if (server == null) return;

        Iterator<Map.Entry<UUID, Session>> iterator = SESSIONS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Session> entry = iterator.next();
            if (entry.getValue().speaker() == speaker) {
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

        if (player.server.getTickCount() >= session.endTick()) {
            // The client hides it on its own when the time is up
            SESSIONS.remove(player.getUUID());
            return;
        }

        Entity speaker = session.speaker();
        if (speaker != null && (!speaker.isAlive()
                || speaker.level() != player.level()
                || speaker.distanceToSqr(player) > MAX_DISTANCE * MAX_DISTANCE)) {
            end(player);
        }
    }

    public static void remove(ServerPlayer player) {
        SESSIONS.remove(player.getUUID());
    }

    public static void clear() {
        SESSIONS.clear();
    }
}
