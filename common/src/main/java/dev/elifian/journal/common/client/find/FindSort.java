package dev.elifian.journal.common.client.find;

import dev.elifian.journal.common.client.catalog.CatalogSort;
import dev.elifian.journal.common.find.FindEntry;
import dev.elifian.journal.common.find.FindService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public enum FindSort implements CatalogSort<FindEntry> {
    NAME,
    NEWEST;

    private static final Comparator<FindEntry> BY_NAME = Comparator.comparing(entry -> FindService.name(entry).getString(), String.CASE_INSENSITIVE_ORDER);

    @Override
    public String key() {
        return "finds.sort." + name().toLowerCase(Locale.ROOT);
    }

    @Override
    public List<FindEntry> order(List<FindEntry> oldestFirst) {
        List<FindEntry> ordered = new ArrayList<>(oldestFirst);
        switch (this) {
            case NAME -> ordered.sort(BY_NAME);
            case NEWEST -> Collections.reverse(ordered);
        }
        return ordered;
    }
}
