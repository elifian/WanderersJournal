package dev.elifian.journal.common.map;

public record SharingSettings(SharingScope scope, int radius, int maxMaps, int refreshTicks) {

    // Snapshot publication: see ServerSettings.
    private static volatile SharingSettings current = new SharingSettings(SharingScope.TEAM, 0, 32, 30);

    public static SharingSettings current() {
        return current;
    }

    public static void set(SharingSettings settings) {
        current = settings;
    }
}
