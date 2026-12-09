package dev.elifian.journal.common.find;

public record FindSettings(int scanTicks) {

    // Snapshot publication: see ServerSettings.
    private static volatile FindSettings current;

    public static FindSettings current() {
        return current;
    }

    public static void set(FindSettings settings) {
        current = settings;
    }
}
