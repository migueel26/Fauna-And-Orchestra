package net.migueel26.faunaandorchestra.dialogue;

import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * What an entity says in one go: one or more lines shown one after another in the same box.
 * Each line is its own translation key, e.g. {@code RESOURCE + "5a"}, {@code RESOURCE + "5b"}.
 */
public record Conversation(List<Component> lines) {
    public Conversation {
        if (lines.isEmpty()) throw new IllegalArgumentException("A conversation needs at least one line");
        lines = List.copyOf(lines);
    }

    public static Conversation of(Component... lines) {
        return new Conversation(List.of(lines));
    }
}
