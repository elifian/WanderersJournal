package dev.elifian.journal.common.client.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.data.DataFiles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.ExtraCodecs.TagOrElementLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.network.chat.FontDescription;
//#endif

public final class MarginNotes extends SimplePreparableReloadListener<Map<String, MarginNotes.Book>> {

    private static final FileToIdConverter FILES = FileToIdConverter.json("wanderers_journal/notes");
    private static final Codec<List<String>> LINES = ExtraCodecs.NON_EMPTY_STRING.listOf();
//#if MC >= 26.1
    //$$ private static final Style QUILL = Style.EMPTY.withFont(new FontDescription.Resource(WanderersJournal.id("quill")));
//#else
    private static final Style QUILL = Style.EMPTY.withFont(WanderersJournal.id("quill"));
//#endif
    private static final String FALLBACK_LANGUAGE = "en_us";
    private static final int SPREAD = 4;
    private static Map<String, Book> books = Map.of();
    private static String language = "";
    private static Book book = Book.EMPTY;

    static Book book() {
        String selected = Minecraft.getInstance().getLanguageManager().getSelected();
        if (!selected.equals(language)) {
            language = selected;
            book = books.getOrDefault(selected, books.getOrDefault(FALLBACK_LANGUAGE, Book.EMPTY));
        }
        return book;
    }

    @Override
    protected Map<String, Book> prepare(ResourceManager manager, ProfilerFiller profiler) {
        List<PackResources> packs = manager.listPacks().toList();
        List<Map.Entry<ResourceLocation, Resource>> files = new ArrayList<>();
        FILES.listMatchingResourceStacks(manager).forEach((location, stack) -> stack.forEach(resource -> files.add(Map.entry(location, resource))));
        Comparator<Map.Entry<ResourceLocation, Resource>> topPackFirst = Comparator.comparingInt(file -> -packs.indexOf(file.getValue().source()));
        files.sort(topPackFirst.thenComparing(Map.Entry::getKey));
        Map<String, Draft> drafts = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> file : files) {
            Definition definition = DataFiles.read("map notes", file.getKey(), file.getValue(), Definition.CODEC);
            if (definition != null) {
                drafts.computeIfAbsent(FILES.fileToId(file.getKey()).getPath(), key -> new Draft()).add(definition);
            }
        }
        Map<String, Book> prepared = new HashMap<>();
        drafts.forEach((fileLanguage, draft) -> prepared.put(fileLanguage, draft.book()));
        return prepared;
    }

    @Override
    protected void apply(Map<String, Book> prepared, ResourceManager manager, ProfilerFiller profiler) {
        books = prepared;
        language = "";
    }

    private static int stride(int size) {
        int best = 1;
        int bestGap = 0;
        for (int stride = 1; stride < size && bestGap < SPREAD; stride++) {
            int gap = repeatGap(stride, size);
            if (gap > bestGap) {
                best = stride;
                bestGap = gap;
            }
        }
        return best;
    }

    private static int repeatGap(int stride, int size) {
        for (int gap = 1; gap < SPREAD; gap++) {
            for (int dz = -gap; dz <= gap; dz++) {
                for (int dx = -gap; dx <= gap; dx++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) == gap && Math.floorMod(dx + stride * dz, size) == 0) {
                        return gap;
                    }
                }
            }
        }
        return SPREAD;
    }

    record NoteList(List<FormattedCharSequence> lines, int stride) {

        static final NoteList EMPTY = new NoteList(List.of(), 1);

        boolean isEmpty() {
            return lines.isEmpty();
        }

        FormattedCharSequence at(int slotX, int slotZ, int seed) {
            return lines.get(start(slotX, slotZ, seed));
        }

        @Nullable FormattedCharSequence first(int slotX, int slotZ, int seed, List<FormattedCharSequence> taken) {
            int start = start(slotX, slotZ, seed);
            for (int i = 0; i < lines.size(); i++) {
                FormattedCharSequence line = lines.get((start + i) % lines.size());
                if (!taken.contains(line)) return line;
            }
            return null;
        }

        private int start(int slotX, int slotZ, int seed) {
            return Math.floorMod(slotX + (long) stride * slotZ + seed, lines.size());
        }
    }

    record BiomeNotes(List<ResourceLocation> ids, List<TagKey<Biome>> tags, NoteList notes) {

        boolean matches(Holder.Reference<Biome> biome) {
            return ids.contains(biome.key().location()) || tags.stream().anyMatch(biome::is);
        }
    }

    record Book(NoteList notes, Map<ResourceLocation, NoteList> dimensions, List<BiomeNotes> biomes, Map<ResourceLocation, NoteList> near) {

        static final Book EMPTY = new Book(NoteList.EMPTY, Map.of(), List.of(), Map.of());

        NoteList forDimension(ResourceLocation dimension) {
            return dimensions.getOrDefault(dimension, notes);
        }

        @Nullable NoteList forBiome(ResourceLocation biome) {
            ClientLevel level = Minecraft.getInstance().level;
            if (level == null) return null;
            Optional<Holder.Reference<Biome>> holder = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(biome);
            if (holder.isEmpty()) return null;
            for (BiomeNotes entry : biomes) {
                if (entry.matches(holder.get())) return entry.notes();
            }
            return null;
        }

        @Nullable NoteList near(ResourceLocation context) {
            return near.get(context);
        }

        int widest(Font font) {
            Stream<NoteList> lists = Stream.of(Stream.of(notes), dimensions.values().stream(), biomes.stream().map(BiomeNotes::notes), near.values().stream()).flatMap(stream -> stream);
            return lists.flatMap(list -> list.lines().stream()).mapToInt(font::width).max().orElse(0);
        }
    }

    private static final class Draft {

        private final List<String> notes = new ArrayList<>();
        private final Map<String, FormattedCharSequence> texts = new HashMap<>();
        private final Map<ResourceLocation, List<String>> dimensions = new LinkedHashMap<>();
        private final List<BiomeDefinition> biomes = new ArrayList<>();
        private final Map<ResourceLocation, List<String>> near = new LinkedHashMap<>();

        private void add(Definition definition) {
            notes.addAll(definition.notes());
            definition.dimensions().forEach((dimension, lines) -> dimensions.computeIfAbsent(dimension,
                    key -> new ArrayList<>()).addAll(lines));
            biomes.addAll(definition.biomes());
            definition.near().forEach((context, lines) -> near.computeIfAbsent(context, key -> new ArrayList<>()).addAll(lines));
        }

        private Book book() {
            Map<ResourceLocation, NoteList> byDimension = new HashMap<>();
            dimensions.forEach((dimension, lines) -> byDimension.put(dimension, noteList(dimension.toString(), lines)));
            List<BiomeNotes> byBiome = biomes.stream().filter(entry -> !entry.notes().isEmpty()).map(this::biomeNotes).toList();
            Map<ResourceLocation, NoteList> byContext = new HashMap<>();
            for (Map.Entry<ResourceLocation, List<String>> entry : near.entrySet()) {
                if (!entry.getValue().isEmpty()) {
                    byContext.put(entry.getKey(), noteList(NoteContexts.key(entry.getKey()), entry.getValue()));
                }
            }
            return new Book(noteList("notes", notes), byDimension, byBiome, byContext);
        }

        private BiomeNotes biomeNotes(BiomeDefinition entry) {
            List<ResourceLocation> ids = entry.match().stream().filter(match -> !match.tag()).map(TagOrElementLocation::id).toList();
            List<TagKey<Biome>> tags = entry.match().stream().filter(TagOrElementLocation::tag).map(match -> TagKey.create(Registries.BIOME, match.id())).toList();
            return new BiomeNotes(ids, tags, noteList(entry.match().toString(), entry.notes()));
        }

        private NoteList noteList(String name, List<String> lines) {
            List<String> distinct = new ArrayList<>(new LinkedHashSet<>(lines));
            Collections.shuffle(distinct, new Random(name.hashCode()));
            return new NoteList(distinct.stream().map(this::text).toList(), stride(distinct.size()));
        }

        private FormattedCharSequence text(String line) {
            return texts.computeIfAbsent(line, key -> Component.literal(key).withStyle(QUILL).getVisualOrderText());
        }
    }

    record BiomeDefinition(List<TagOrElementLocation> match, List<String> notes) {

        private static final Codec<BiomeDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ExtraCodecs.nonEmptyList(ExtraCodecs.TAG_OR_ELEMENT_ID.listOf()).fieldOf("match").forGetter(BiomeDefinition::match),
                LINES.fieldOf("notes").forGetter(BiomeDefinition::notes)).apply(instance, BiomeDefinition::new));
    }

    record Definition(List<String> notes, Map<ResourceLocation, List<String>> dimensions, List<BiomeDefinition> biomes, Map<ResourceLocation, List<String>> near) {

        static final Codec<Definition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                LINES.optionalFieldOf("notes", List.of()).forGetter(Definition::notes),
                Codec.unboundedMap(ResourceLocation.CODEC, LINES).optionalFieldOf("dimensions", Map.of()).forGetter(Definition::dimensions),
                BiomeDefinition.CODEC.listOf().optionalFieldOf("biomes", List.of()).forGetter(Definition::biomes),
                Codec.unboundedMap(NoteContexts.KEY_CODEC, LINES).optionalFieldOf("near", Map.of()).forGetter(Definition::near)).apply(instance, Definition::new));
    }
}
