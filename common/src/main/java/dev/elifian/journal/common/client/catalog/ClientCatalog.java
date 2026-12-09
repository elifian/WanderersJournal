package dev.elifian.journal.common.client.catalog;

import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.JournalToast;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.network.s2c.CatalogPhoto;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Client copy of one server catalog: entries, what the player found and the attached photos.
 */
public final class ClientCatalog<E, C> {

    private final Map<ResourceLocation, E> entries = new LinkedHashMap<>();
    private final Set<ResourceLocation> found = new LinkedHashSet<>();
    private final Map<ResourceLocation, ItemStack> photos = new HashMap<>();
    private final JournalModule module;
    private final Component discoveryTitle;
    private final Function<E, ResourceLocation> key;
    private final Function<E, Component> name;
    private final Function<E, Collection<C>> chapters;
    private final Comparator<Progress<C>> chapterOrder;
    private List<E> ordered = List.of();
    private int known;
    private List<Progress<C>> progress = List.of();
    private boolean stale = true;
    private int revision;

    public ClientCatalog(JournalModule module, Component discoveryTitle, Function<E, ResourceLocation> key, Function<E, Component> name, Function<E, Collection<C>> chapters, Comparator<Progress<C>> chapterOrder) {
        this.module = module;
        this.discoveryTitle = discoveryTitle;
        this.key = key;
        this.name = name;
        this.chapters = chapters;
        this.chapterOrder = chapterOrder;
    }

    public record Progress<C>(C chapter, int found, int total) {
    }

    public void acceptEntries(boolean replace, List<E> received) {
        if (replace) entries.clear();
        for (E entry : received) entries.put(key.apply(entry), entry);
        changed();
    }

    public void acceptProgress(boolean replace, List<ResourceLocation> discovered, List<CatalogPhoto> attached, List<ResourceLocation> detached) {
        if (replace) {
            found.clear();
            photos.clear();
        }
        for (ResourceLocation id : discovered) {
            E entry = entries.get(id);
            if (found.add(id) && !replace && entry != null && ClientModules.enabled(module)) {
                JournalToast.discovery(discoveryTitle, name.apply(entry));
            }
        }
        for (CatalogPhoto photo : attached) photos.put(photo.id(), photo.stack());
        detached.forEach(photos::remove);
        changed();
    }

    public void clear() {
        entries.clear();
        found.clear();
        photos.clear();
        changed();
    }

    public int revision() {
        return revision;
    }

    public boolean available() {
        return !entries.isEmpty();
    }

    public @Nullable E entry(ResourceLocation id) {
        return entries.get(id);
    }

    public ItemStack photo(ResourceLocation id) {
        return photos.getOrDefault(id, ItemStack.EMPTY);
    }

    /**
     * Found entries in discovery order, then missing ones by id.
     */
    public List<E> entries() {
        refresh();
        return ordered;
    }

    public List<E> found() {
        refresh();
        return ordered.subList(0, known);
    }

    public List<E> missing() {
        refresh();
        return ordered.subList(known, ordered.size());
    }

    public List<Progress<C>> progress() {
        refresh();
        return progress;
    }

    private void changed() {
        stale = true;
        revision++;
    }

    private void refresh() {
        if (!stale) return;
        List<E> list = new ArrayList<>();
        for (ResourceLocation id : found) {
            E entry = entries.get(id);
            if (entry != null) list.add(entry);
        }
        known = list.size();
        List<E> missing = new ArrayList<>();
        for (E entry : entries.values()) if (!found.contains(key.apply(entry))) missing.add(entry);
        missing.sort(Comparator.comparing(key));
        list.addAll(missing);
        ordered = List.copyOf(list);
        Map<C, int[]> counts = new LinkedHashMap<>();
        for (E entry : entries.values()) {
            boolean studied = found.contains(key.apply(entry));
            for (C chapter : chapters.apply(entry)) {
                int[] count = counts.computeIfAbsent(chapter, any -> new int[2]);
                if (studied) count[0]++;
                count[1]++;
            }
        }
        List<Progress<C>> rows = new ArrayList<>();
        counts.forEach((chapter, count) -> rows.add(new Progress<>(chapter, count[0], count[1])));
        rows.sort(chapterOrder);
        progress = List.copyOf(rows);
        stale = false;
    }
}
