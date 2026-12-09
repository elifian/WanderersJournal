package dev.elifian.journal.common.client.bestiary;

import dev.elifian.journal.common.api.BestiaryEntry;
import dev.elifian.journal.common.client.catalog.CatalogSort;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public enum BestiarySort implements CatalogSort<BestiaryEntry> {
    NAME,
    NEWEST,
    DANGER;

    private static final Comparator<BestiaryEntry> BY_NAME = Comparator.comparing(ClientBestiary::name, String.CASE_INSENSITIVE_ORDER);
    private static final Comparator<BestiaryEntry> BY_DANGER = Comparator.comparingInt(BestiaryEntry::danger).thenComparingDouble(BestiaryEntry::attack).reversed().thenComparing(BY_NAME);

    @Override
    public String key() {
        return "bestiary.sort." + name().toLowerCase(Locale.ROOT);
    }

    @Override
    public List<BestiaryEntry> order(List<BestiaryEntry> oldestFirst) {
        List<BestiaryEntry> ordered = new ArrayList<>(oldestFirst);
        switch (this) {
            case NAME -> ordered.sort(BY_NAME);
            case NEWEST -> Collections.reverse(ordered);
            case DANGER -> ordered.sort(BY_DANGER);
        }
        return ordered;
    }
}
