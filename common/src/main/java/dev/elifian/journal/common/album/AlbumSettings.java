package dev.elifian.journal.common.album;

public record AlbumSettings(int maxEntries, int maxText) {

    public static final int DEFAULT_ENTRIES = 256;
    public static final int DEFAULT_TEXT = 512;

    // Snapshot publication: see ServerSettings.
    private static volatile AlbumSettings current;

    public static AlbumSettings current() {
        return current;
    }

    public static void set(AlbumSettings settings) {
        current = settings;
    }
}
