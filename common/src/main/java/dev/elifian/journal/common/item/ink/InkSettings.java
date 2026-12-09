package dev.elifian.journal.common.item.ink;

public record InkSettings(InkMode mode, int blocksPerDye, int multiDyeMultiplier) {

    // Snapshot publication: see ServerSettings.
    private static volatile InkSettings current = new InkSettings(InkMode.DYE, 256, 8);

    public static InkSettings current() {
        return current;
    }

    public static void set(InkSettings settings) {
        current = settings;
    }
}
