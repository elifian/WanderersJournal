package dev.elifian.journal.common.stroke;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public record StrokeSettings(int maxPerPlayer, int maxPoints) {

    // Snapshot publication: see ServerSettings.
    private static volatile StrokeSettings current;

    public static StrokeSettings current() {
        return current;
    }

    public static void set(StrokeSettings settings) {
        current = settings;
    }

    /** Why an accepted stroke is refused for a player who owns {@code ownedStrokes}, or null when it fits. */
    public @Nullable Component refusal(int ownedStrokes, Stroke accepted) {
        if (ownedStrokes >= maxPerPlayer) {
            return Component.translatable("message.wanderers_journal.stroke_limit", maxPerPlayer);
        }
        return accepted.points() > maxPoints ? Component.translatable("message.wanderers_journal.stroke_too_long", maxPoints) : null;
    }
}
