package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.catalog.CatalogQuery;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryArt;
import dev.elifian.journal.common.client.scrap.ClientScraps;
import dev.elifian.journal.common.map.RegionPos;
import dev.elifian.journal.common.map.rules.BiomeTile;
import dev.elifian.journal.common.map.rules.MapRules;
import dev.elifian.journal.common.map.rules.MapRulesListener;
import dev.elifian.journal.common.map.rules.StructureRule;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.scrap.TornPatch;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

public final class MapSearch {

    private static final int REGIONS_PER_FRAME = 64;
    private static final int LAST_ROW = RegionPos.ROW - 1;
    private static final int REGION_BLOCKS = RegionPos.ROW * MapRenderer.CHUNK_BLOCKS;
    private static final int SHADE = 0x5A2F5FA8;
    private static final int OUTLINE = 0xE0233A70;
    private static final int STRUCTURE_SHADE = 0x302F5FA8;
    private static final int STRUCTURE_PADDING = 2;
    private static final int STRUCTURE_GAP = 2;
    private static final double OUTLINE_CHUNK_PIXELS = 3.0;
    private static final String TILE_KEY = "journal." + WanderersJournal.MOD_ID + ".map.tile.";
    private static final String FIND_KEY = "find.";
    private static final String HILLS = "_hills";
    private static final CatalogQuery.Facets<Tile> FACETS = new CatalogQuery.Facets<>() {
        @Override
        public boolean named(Tile tile, String text) {
            return tile.name().contains(text) || tile.id().getPath().replace('_', ' ').contains(text) || tile.biome() != null && tile.biome().key().location().getPath().replace('_', ' ').contains(text);
        }

        @Override
        public ResourceLocation id(Tile tile) {
            if (tile.biome() != null) return tile.biome().key().location();
            return tile.structure() != null ? tile.structure() : tile.id();
        }

        @Override
        public boolean tagged(Tile tile, String text) {
            return tile.biome() != null && CatalogQuery.tagged(tile.biome(), text);
        }

        @Override
        public String description(Tile tile) {
            return "";
        }
    };

    private static final Long2ObjectOpenHashMap<Scan> SCANS = new Long2ObjectOpenHashMap<>();
    private static String query = "";
    private static @Nullable CatalogQuery<Tile> parsed;
    private static @Nullable ResourceKey<Level> dimension;
    private static Match[] matching = new Match[0];
    private static long paletteStamp = -1L;
    private static boolean hearsayShown;
    private static List<TornPatch> tornSkipped = List.of();
    private static List<TornPatch> tornShown = List.of();
    private static int hits;
    private static int structureHits;
    private static boolean indexing;
    private static int place = -1;
    private static int places;
    private static @Nullable LongArrayList centres;
    private static @Nullable List<Box> boxes;
    private static @Nullable RegistryAccess indexedRegistries;
    private static @Nullable ResourceManager indexedResources;
    private static BiomeIndex biomeIndex = BiomeIndex.EMPTY;

    private MapSearch() {
    }

    public static void search(String text) {
        String trimmed = text.strip();
        if (trimmed.equals(query)) return;
        clear();
        if (trimmed.isEmpty()) return;
        query = trimmed;
        parsed = CatalogQuery.parse(trimmed, FACETS);
        indexing = true;
    }

    public static void clear() {
        SCANS.clear();
        centres = null;
        boxes = null;
        query = "";
        parsed = null;
        dimension = null;
        hits = 0;
        structureHits = 0;
        indexing = false;
        place = -1;
        places = 0;
    }

    public static boolean available() {
        return ClientModules.enabled(JournalModule.SEARCH);
    }

    public static OptionalLong next(double blockX, double blockZ, int direction) {
        if (centres == null) centres = centres();
        if (centres.isEmpty()) return OptionalLong.empty();
        centres.sort((long first, long second) -> Double.compare(MapRenderer.chunkCentreDistanceSqr(first, blockX, blockZ), MapRenderer.chunkCentreDistanceSqr(second, blockX, blockZ)));
        places = centres.size();
        place = place < 0 ? (direction > 0 ? 0 : places - 1) : Math.floorMod(place + direction, places);
        return OptionalLong.of(centres.getLong(place));
    }

    static void render(GuiGraphics graphics, MapProjection view) {
        if (parsed == null || !available()) return;
        index(view.dimension());
        double size = MapRenderer.CHUNK_BLOCKS * view.scale();
        double span = size * RegionPos.ROW;
        boolean outlined = size >= OUTLINE_CHUNK_PIXELS;
        int right = view.left() + view.width();
        int bottom = view.top() + view.height();
        for (Long2ObjectMap.Entry<Scan> entry : Long2ObjectMaps.fastIterable(SCANS)) {
            Scan scan = entry.getValue();
            if (scan.count() == 0) continue;
            int regionX = ChunkPos.getX(entry.getLongKey());
            int regionZ = ChunkPos.getZ(entry.getLongKey());
            double x = view.screenXNearest(regionX * REGION_BLOCKS);
            double y = view.screenYNearest(regionZ * REGION_BLOCKS);
            if (x + span < view.left() || y + span < view.top() || x > right || y > bottom) continue;
            shade(graphics, scan, x, y, size);
            if (outlined) outline(graphics, scan, regionX, regionZ, x, y, size);
        }
        for (Box box : boxes()) outlineStructure(graphics, view, box, size, right, bottom);
    }

    private static void index(ResourceKey<Level> shown) {
        List<ResourceLocation> ids = ClientMapCache.paletteIds(shown);
        long shownPalette = ClientMapCache.paletteStamp(shown);
        if (!shown.equals(dimension) || shownPalette != paletteStamp || hearsayShown != ClientModules.enabled(JournalModule.HEARSAY) || ClientScraps.torn() != tornSkipped) {
            dimension = shown;
            paletteStamp = shownPalette;
            hearsayShown = ClientModules.enabled(JournalModule.HEARSAY);
            tornSkipped = ClientScraps.torn();
            tornShown = tornSkipped.stream().filter(patch -> patch.dimension().equals(shown)).toList();
            matching = match(ids);
            SCANS.clear();
            centres = null;
            boxes = null;
            hits = 0;
            structureHits = 0;
        }
        Long2ObjectMap<ClientMapCache.Region> regions = ClientMapCache.regions(shown);
        for (ObjectIterator<Long2ObjectMap.Entry<Scan>> scans = SCANS.long2ObjectEntrySet().fastIterator(); scans.hasNext(); ) {
            Long2ObjectMap.Entry<Scan> entry = scans.next();
            if (regions.containsKey(entry.getLongKey())) continue;
            hits -= entry.getValue().count();
            structureHits -= entry.getValue().structureCount();
            if (entry.getValue().structureCount() != 0) boxes = null;
            scans.remove();
            centres = null;
        }
        int budget = REGIONS_PER_FRAME;
        indexing = false;
        for (Long2ObjectMap.Entry<ClientMapCache.Region> entry : Long2ObjectMaps.fastIterable(regions)) {
            Scan old = SCANS.get(entry.getLongKey());
            if (old != null && old.stamp() == entry.getValue().stamp()) continue;
            if (budget-- == 0) {
                indexing = true;
                return;
            }
            Scan scan = scan(entry.getLongKey(), entry.getValue());
            hits += scan.count() - (old == null ? 0 : old.count());
            structureHits += scan.structureCount() - (old == null ? 0 : old.structureCount());
            if (scan.structureCount() != 0 || old != null && old.structureCount() != 0) boxes = null;
            SCANS.put(entry.getLongKey(), scan);
            centres = null;
        }
    }

    private static Scan scan(long key, ClientMapCache.Region region) {
        int regionX = ChunkPos.getX(key);
        int regionZ = ChunkPos.getZ(key);
        int[] rows = new int[RegionPos.ROW];
        int[] structureRows = new int[RegionPos.ROW];
        int count = 0;
        int structureCount = 0;
        for (int index = 0; index < RegionPos.CHUNKS; index++) {
            short tile = region.tile(index);
            if (tile == 0 || tile >= matching.length || matching[tile] == Match.NONE) continue;
            if (torn(RegionPos.chunkX(regionX, index), RegionPos.chunkZ(regionZ, index))) continue;
            int bit = 1 << (index & RegionPos.MASK);
            if (matching[tile] == Match.STRUCTURE) {
                structureRows[index >> RegionPos.SHIFT] |= bit;
                structureCount++;
            } else {
                rows[index >> RegionPos.SHIFT] |= bit;
                count++;
            }
        }
        return new Scan(region.stamp(), rows, count, structureRows, structureCount);
    }

    private static boolean torn(int chunkX, int chunkZ) {
        for (TornPatch patch : tornShown) {
            if (patch.torn(chunkX, chunkZ)) return true;
        }
        return false;
    }

    private static Match[] match(List<ResourceLocation> ids) {
        BiomeIndex index = biomeIndex();
        Match[] matches = new Match[ids.size()];
        Arrays.fill(matches, Match.NONE);
        for (int i = 1; i < matches.length; i++) matches[i] = match(ids.get(i), index);
        return matches;
    }

    private static Match match(ResourceLocation id, BiomeIndex index) {
        Holder.Reference<Biome> namesake = biome(id.getPath(), index.byPath());
        String key = TILE_KEY + id.getPath();
        String name = (Language.getInstance().has(key) ? I18n.get(key) : BestiaryArt.biome(namesake != null ? namesake.key().location() : id).getString()).toLowerCase(Locale.ROOT);
        Set<ResourceLocation> structures = index.structures().getOrDefault(id, Set.of());
        if (!structures.isEmpty()) {
            boolean found = structures.stream().anyMatch(structure -> parsed.test(new Tile(id, null, structure, name + "\n" + structureName(structure).toLowerCase(Locale.ROOT))));
            return found ? Match.STRUCTURE : Match.NONE;
        }
        Set<Holder.Reference<Biome>> biomes = new LinkedHashSet<>(index.byTile().getOrDefault(id, Set.of()));
        if (namesake != null) biomes.add(namesake);
        if (biomes.isEmpty()) return parsed.test(new Tile(id, null, null, name)) ? Match.TERRAIN : Match.NONE;
        boolean found = biomes.stream().anyMatch(biome -> parsed.test(new Tile(id, biome, null, name + "\n" + BestiaryArt.biome(biome.key().location()).getString().toLowerCase(Locale.ROOT))));
        return found ? Match.TERRAIN : Match.NONE;
    }

    private static String structureName(ResourceLocation structure) {
        String words = structure.getPath().replace('_', ' ');
        String key = FIND_KEY + structure.getNamespace() + "." + structure.getPath();
        return Language.getInstance().has(key) ? words + "\n" + I18n.get(key) : words;
    }

    private static BiomeIndex biomeIndex() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return BiomeIndex.EMPTY;
        RegistryAccess registries = minecraft.level.registryAccess();
        IntegratedServer server = minecraft.getSingleplayerServer();
        ResourceManager resources = server != null ? server.getResourceManager() : null;
        if (registries != indexedRegistries || resources != indexedResources) {
            indexedRegistries = registries;
            indexedResources = resources;
            biomeIndex = BiomeIndex.of(registries, resources != null ? MapRulesListener.read(resources) : MapRulesListener.shipped());
        }
        return biomeIndex;
    }

    private static Holder.Reference<Biome> vanillaFirst(Holder.Reference<Biome> kept, Holder.Reference<Biome> other) {
        return kept.key().location().getNamespace().equals(ResourceLocation.DEFAULT_NAMESPACE) ? kept : other;
    }

    private static @Nullable Holder.Reference<Biome> biome(String tilePath, Map<String, Holder.Reference<Biome>> biomes) {
        String path = tilePath.endsWith(HILLS) ? tilePath.substring(0, tilePath.length() - HILLS.length()) : tilePath;
        Holder.Reference<Biome> exact = biomes.get(path);
        if (exact != null) return exact;
        for (int split = path.indexOf('_'); split > 0; split = path.indexOf('_', split + 1)) {
            Holder.Reference<Biome> prefixed = biomes.get(path.substring(split + 1));
            if (prefixed != null && prefixed.key().location().getNamespace().contains(path.substring(0, split))) {
                return prefixed;
            }
        }
        return null;
    }

    private static void shade(GuiGraphics graphics, Scan scan, double x, double y, double size) {
        for (int row = 0; row < RegionPos.ROW; row++) {
            int bits = scan.rows()[row];
            if (bits == 0) continue;
            int top = Mth.floor(y + row * size);
            int bottom = Math.max(top + 1, Mth.floor(y + (row + 1) * size));
            runs(graphics, bits, x, size, top, bottom, SHADE);
        }
    }

    private static void outline(GuiGraphics graphics, Scan scan, int regionX, int regionZ, double x, double y, double size) {
        int[] north = rows(regionX, regionZ - 1);
        int[] south = rows(regionX, regionZ + 1);
        int[] west = rows(regionX - 1, regionZ);
        int[] east = rows(regionX + 1, regionZ);
        int[] rows = scan.rows();
        for (int row = 0; row < RegionPos.ROW; row++) {
            int bits = rows[row];
            if (bits == 0) continue;
            int top = Mth.floor(y + row * size);
            int bottom = Math.max(top + 1, Mth.floor(y + (row + 1) * size));
            int above = row > 0 ? rows[row - 1] : north[LAST_ROW];
            int below = row < LAST_ROW ? rows[row + 1] : south[0];
            runs(graphics, bits & ~above, x, size, top, top + 1, OUTLINE);
            runs(graphics, bits & ~below, x, size, bottom - 1, bottom, OUTLINE);
            sides(graphics, bits & ~(bits << 1 | west[row] >>> LAST_ROW), x, size, top, bottom, 0);
            sides(graphics, bits & ~(bits >>> 1 | east[row] << LAST_ROW), x, size, top, bottom, 1);
        }
    }

    private static int[] rows(int regionX, int regionZ) {
        Scan scan = SCANS.get(ChunkPos.asLong(regionX, regionZ));
        return scan != null ? scan.rows() : Scan.NONE;
    }

    private static void runs(GuiGraphics graphics, int bits, double x, double size, int top, int bottom, int color) {
        while (bits != 0) {
            int start = Integer.numberOfTrailingZeros(bits);
            int length = Integer.numberOfTrailingZeros(~(bits >>> start));
            bits &= length == Integer.SIZE ? 0 : ~(((1 << length) - 1) << start);
            int left = Mth.floor(x + start * size);
            graphics.fill(left, top, Math.max(left + 1, Mth.floor(x + (start + length) * size)), bottom, color);
        }
    }

    private static void sides(GuiGraphics graphics, int bits, double x, double size, int top, int bottom, int side) {
        while (bits != 0) {
            int column = Integer.numberOfTrailingZeros(bits);
            bits &= bits - 1;
            int edge = Mth.floor(x + (column + side) * size) - side;
            graphics.fill(edge, top, edge + 1, bottom, OUTLINE);
        }
    }

    private static void outlineStructure(GuiGraphics graphics, MapProjection view, Box box, double size, int viewRight, int viewBottom) {
        double x = view.screenXNearest(box.minX() * MapRenderer.CHUNK_BLOCKS);
        double y = view.screenYNearest(box.minZ() * MapRenderer.CHUNK_BLOCKS);
        int left = Mth.floor(x) - STRUCTURE_PADDING;
        int top = Mth.floor(y) - STRUCTURE_PADDING;
        int right = Math.max(Mth.floor(x) + 1, Mth.floor(x + (box.maxX() - box.minX() + 1) * size)) + STRUCTURE_PADDING;
        int bottom = Math.max(Mth.floor(y) + 1, Mth.floor(y + (box.maxZ() - box.minZ() + 1) * size)) + STRUCTURE_PADDING;
        if (right < view.left() || bottom < view.top() || left > viewRight || top > viewBottom) return;
        graphics.fill(left, top, right, bottom, STRUCTURE_SHADE);
        graphics.renderOutline(left, top, right - left, bottom - top, OUTLINE);
    }

    private static LongArrayList centres() {
        LongArrayList found = new LongArrayList();
        LongOpenHashSet seen = new LongOpenHashSet(hits);
        LongArrayList area = new LongArrayList();
        for (Long2ObjectMap.Entry<Scan> entry : Long2ObjectMaps.fastIterable(SCANS)) {
            int[] rows = entry.getValue().rows();
            int baseX = ChunkPos.getX(entry.getLongKey()) << RegionPos.SHIFT;
            int baseZ = ChunkPos.getZ(entry.getLongKey()) << RegionPos.SHIFT;
            for (int row = 0; row < RegionPos.ROW; row++) {
                for (int bits = rows[row]; bits != 0; bits &= bits - 1) {
                    long chunk = ChunkPos.asLong(baseX + Integer.numberOfTrailingZeros(bits), baseZ + row);
                    if (!seen.add(chunk)) continue;
                    flood(chunk, seen, area);
                    found.add(middle(area));
                    area.clear();
                }
            }
        }
        for (Box box : boxes()) found.add(box.centre());
        return found;
    }

    private static List<Box> boxes() {
        if (boxes == null) boxes = joinStructures();
        return boxes;
    }

    private static List<Box> joinStructures() {
        LongArrayList chunks = new LongArrayList(structureHits);
        for (Long2ObjectMap.Entry<Scan> entry : Long2ObjectMaps.fastIterable(SCANS)) {
            int[] rows = entry.getValue().structureRows();
            int baseX = ChunkPos.getX(entry.getLongKey()) << RegionPos.SHIFT;
            int baseZ = ChunkPos.getZ(entry.getLongKey()) << RegionPos.SHIFT;
            for (int row = 0; row < RegionPos.ROW; row++) {
                for (int bits = rows[row]; bits != 0; bits &= bits - 1) {
                    chunks.add(ChunkPos.asLong(baseX + Integer.numberOfTrailingZeros(bits), baseZ + row));
                }
            }
        }
        LongOpenHashSet remaining = new LongOpenHashSet(chunks);
        List<Box> joined = new ArrayList<>();
        LongArrayList group = new LongArrayList();
        for (int i = 0; i < chunks.size(); i++) {
            long start = chunks.getLong(i);
            if (!remaining.remove(start)) continue;
            group.add(start);
            joined.add(join(group, remaining));
            group.clear();
        }
        return joined;
    }

    private static Box join(LongArrayList group, LongOpenHashSet remaining) {
        int minX = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (int next = 0; next < group.size(); next++) {
            int chunkX = ChunkPos.getX(group.getLong(next));
            int chunkZ = ChunkPos.getZ(group.getLong(next));
            minX = Math.min(minX, chunkX);
            minZ = Math.min(minZ, chunkZ);
            maxX = Math.max(maxX, chunkX);
            maxZ = Math.max(maxZ, chunkZ);
            for (int dz = -STRUCTURE_GAP; dz <= STRUCTURE_GAP; dz++) {
                for (int dx = -STRUCTURE_GAP; dx <= STRUCTURE_GAP; dx++) {
                    long neighbour = ChunkPos.asLong(chunkX + dx, chunkZ + dz);
                    if (remaining.remove(neighbour)) group.add(neighbour);
                }
            }
        }
        return new Box(minX, minZ, maxX, maxZ);
    }

    private static void flood(long start, LongOpenHashSet seen, LongArrayList area) {
        area.add(start);
        for (int next = 0; next < area.size(); next++) {
            int chunkX = ChunkPos.getX(area.getLong(next));
            int chunkZ = ChunkPos.getZ(area.getLong(next));
            visit(chunkX + 1, chunkZ, seen, area);
            visit(chunkX - 1, chunkZ, seen, area);
            visit(chunkX, chunkZ + 1, seen, area);
            visit(chunkX, chunkZ - 1, seen, area);
        }
    }

    private static void visit(int chunkX, int chunkZ, LongOpenHashSet seen, LongArrayList area) {
        int[] rows = rows(chunkX >> RegionPos.SHIFT, chunkZ >> RegionPos.SHIFT);
        if ((rows[chunkZ & RegionPos.MASK] >>> (chunkX & RegionPos.MASK) & 1) == 0) return;
        long chunk = ChunkPos.asLong(chunkX, chunkZ);
        if (seen.add(chunk)) area.add(chunk);
    }

    private static long middle(LongArrayList area) {
        double sumX = 0.0;
        double sumZ = 0.0;
        for (int i = 0; i < area.size(); i++) {
            sumX += ChunkPos.getX(area.getLong(i));
            sumZ += ChunkPos.getZ(area.getLong(i));
        }
        double middleX = sumX / area.size();
        double middleZ = sumZ / area.size();
        long nearest = area.getLong(0);
        double best = Double.MAX_VALUE;
        for (int i = 0; i < area.size(); i++) {
            long chunk = area.getLong(i);
            double dx = ChunkPos.getX(chunk) - middleX;
            double dz = ChunkPos.getZ(chunk) - middleZ;
            if (dx * dx + dz * dz >= best) continue;
            best = dx * dx + dz * dz;
            nearest = chunk;
        }
        return nearest;
    }

    private record Tile(ResourceLocation id, @Nullable Holder.Reference<Biome> biome, @Nullable ResourceLocation structure, String name) {
    }

    private enum Match {
        NONE,
        TERRAIN,
        STRUCTURE
    }

    private record Box(int minX, int minZ, int maxX, int maxZ) {

        private long centre() {
            return ChunkPos.asLong((minX + maxX) >> 1, (minZ + maxZ) >> 1);
        }
    }

    private record BiomeIndex(Map<String, Holder.Reference<Biome>> byPath, Map<ResourceLocation, Set<Holder.Reference<Biome>>> byTile, Map<ResourceLocation, Set<ResourceLocation>> structures) {

        private static final BiomeIndex EMPTY = new BiomeIndex(Map.of(), Map.of(), Map.of());

        private static BiomeIndex of(RegistryAccess registries, MapRules rules) {
            Map<String, Holder.Reference<Biome>> byPath = new HashMap<>();
            Map<ResourceLocation, Set<Holder.Reference<Biome>>> byTile = new HashMap<>();
            for (Holder.Reference<Biome> biome : registries.registryOrThrow(Registries.BIOME).holders().toList()) {
                byPath.merge(biome.key().location().getPath(), biome, MapSearch::vanillaFirst);
                MapRules.Resolved resolved = rules.biome(biome);
                if (resolved == null) continue;
                BiomeTile tile = resolved.tile();
                for (ResourceLocation drawn : List.of(tile.tile(), tile.hillsTile(), tile.peaksTile())) {
                    byTile.computeIfAbsent(drawn, key -> new LinkedHashSet<>()).add(biome);
                }
            }
            Map<ResourceLocation, Set<ResourceLocation>> structures = new HashMap<>();
            for (StructureRule rule : rules.structures()) {
                Set<ResourceLocation> drawnFor = structures(rule);
                for (ResourceLocation drawn : Stream.of(rule.tile(), rule.tileX(), rule.tileZ()).flatMap(Optional::stream).toList()) {
                    structures.computeIfAbsent(drawn, key -> new LinkedHashSet<>()).addAll(drawnFor);
                }
            }
            return new BiomeIndex(byPath, byTile, structures);
        }

        private static Set<ResourceLocation> structures(StructureRule rule) {
            Set<ResourceLocation> structures = new LinkedHashSet<>();
            // A tag such as #minecraft:village yields the same id as the first folder of vanilla template ids, so both share one search name.
            for (ExtraCodecs.TagOrElementLocation listed : rule.structures()) structures.add(listed.id());
            for (ResourceLocation piece : rule.pieces()) {
                int slash = piece.getPath().indexOf('/');
                if (slash > 0) {
                    structures.add(ResourceLocation.fromNamespaceAndPath(piece.getNamespace(), piece.getPath().substring(0, slash)));
                }
            }
            return structures;
        }
    }

    private record Scan(long stamp, int[] rows, int count, int[] structureRows, int structureCount) {

        private static final int[] NONE = new int[RegionPos.ROW];
    }
}
