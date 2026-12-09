package dev.elifian.journal.common.rumor;

public record RumorSettings(int maxActive, int lookupRange, long lookupMillisPerTick, boolean generateStarts) {

    // Snapshot publication: see ServerSettings.
    private static volatile RumorSettings current = new RumorSettings(8, 10240, 1, true);

    public static RumorSettings current() {
        return current;
    }

    public static void set(RumorSettings settings) {
        current = settings;
    }
}
