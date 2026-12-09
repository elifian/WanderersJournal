package dev.elifian.journal.common.marker;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public record MarkerSettings(Visibility defaultVisibility, int maxPerPlayer, int maxGraves, int teammateTicks, int blockLimit, int blockCheckTicks, MarkerInk ink) {

    // Snapshot publication: see ServerSettings.
    private static volatile MarkerSettings current;

    public static MarkerSettings current() {
        return current;
    }

    public static void set(MarkerSettings settings) {
        current = settings;
    }

    /** Why one more hand-placed marker is refused, or null when it fits. */
    public @Nullable Component refusal(int manualMarkers) {
        return manualMarkers >= maxPerPlayer ? Component.translatable("message.wanderers_journal.marker_limit", maxPerPlayer) : null;
    }
}
