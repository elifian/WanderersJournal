package dev.elifian.journal.common.scrap;

public record ScrapSettings(int maxSize, boolean requireJournal, AfterTearing afterTearing, int cooldownTicks, int maxTornChunks, boolean pasteBack) {

    // Snapshot publication: see ServerSettings.
    private static volatile ScrapSettings current = new ScrapSettings(512, true, AfterTearing.NONE, 20, 65536, true);

    public static ScrapSettings current() {
        return current;
    }

    public static void set(ScrapSettings settings) {
        current = settings;
    }
}
