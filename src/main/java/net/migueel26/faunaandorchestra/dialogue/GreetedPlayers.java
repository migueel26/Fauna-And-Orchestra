package net.migueel26.faunaandorchestra.dialogue;

import net.minecraft.world.entity.player.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Server-side, per-player "good morning": remembers which players an entity has already greeted.
 * Not saved: everyone gets greeted again after the entity is reloaded.
 */
public class GreetedPlayers {
    private final Set<UUID> greeted = new HashSet<>();

    /** Marks the player as greeted. Returns true if this is the first time (since the last reset). */
    public boolean greet(Player player) {
        return greeted.add(player.getUUID());
    }

    public boolean hasGreeted(Player player) {
        return greeted.contains(player.getUUID());
    }

    /** Every player gets the greeting again (e.g. at the start of the koalas' lunch break). */
    public void reset() {
        greeted.clear();
    }
}
