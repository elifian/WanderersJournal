package dev.elifian.journal.common.api;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.elifian.journal.common.bestiary.BestiaryCatalog;
import dev.elifian.journal.common.bestiary.BestiaryService;
import dev.elifian.journal.common.client.map.ClientMapCache;
import dev.elifian.journal.common.find.FindConditions;
import dev.elifian.journal.common.find.FindFiles;
import dev.elifian.journal.common.find.FindService;
import dev.elifian.journal.common.map.MapOwners;
import dev.elifian.journal.common.map.MapScanner;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.map.TileOverrides;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerService;
import dev.elifian.journal.common.marker.MarkerStorage;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.marker.block.BlockMarkers;
import dev.elifian.journal.common.rumor.Rumor;
import dev.elifian.journal.common.rumor.RumorService;
import dev.elifian.journal.common.rumor.RumorTriggers;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Entry point for other mods: map tile providers, teams, map sharing, journal sections, map overlays, photo sources, data kept in the journal, bestiary pages, markers and world wrapping. Register during mod construction or common setup. */
public final class JournalApi {

    private static final List<RegisteredTileProvider> TILE_PROVIDERS = new CopyOnWriteArrayList<>();
    private static final List<TileListener> TILE_LISTENERS = new CopyOnWriteArrayList<>();
    private static final List<TeamProvider> TEAM_PROVIDERS = new CopyOnWriteArrayList<>();
    private static final List<MapSharing> MAP_SHARING = new CopyOnWriteArrayList<>();
    private static final List<MapSharing> TEAMMATES_ONLY = List.of(MapSharing.TEAMMATES);
    private static final List<JournalSection> SECTIONS = new CopyOnWriteArrayList<>();
    private static final List<MapOverlay> OVERLAYS = new CopyOnWriteArrayList<>();
    private static final List<TileTint> TILE_TINTS = new CopyOnWriteArrayList<>();
    private static final Map<ResourceLocation, TileTextureSpec> TILE_TEXTURES = new ConcurrentHashMap<>();
    private static final List<PhotoSource> PHOTO_SOURCES = new CopyOnWriteArrayList<>();
    private static final Map<ResourceLocation, JournalData<?>> JOURNAL_DATA = new ConcurrentHashMap<>();
    private static final List<BestiaryField> BESTIARY_FIELDS = new CopyOnWriteArrayList<>();
    private static volatile WorldWrap worldWrap = dimension -> null;

    private JournalApi() {
    }

    /** Adds a tile provider; a higher priority runs first. Replaces an earlier provider with the same id. */
    public static void registerTileProvider(ResourceLocation id, int priority, TileProvider provider) {
        TILE_PROVIDERS.removeIf(registered -> registered.id().equals(id));
        TILE_PROVIDERS.add(new RegisteredTileProvider(id, priority, provider));
        TILE_PROVIDERS.sort(Comparator.comparingInt(RegisteredTileProvider::priority).reversed());
    }

    /** Asks the map to scan the chunk again, for example after corruption spread into it. Server thread only; unloaded chunks are skipped. */
    public static void rescan(ServerLevel level, ChunkPos chunk) {
        MapScanner.rescan(level, chunk);
    }

    /** The stored tile of a chunk, an override included; null when the chunk was never scanned. The {@code unknown} tile marks a chunk scanned without a match. Server thread only. */
    public static @Nullable ResourceLocation tile(ServerLevel level, ChunkPos chunk) {
        MapServer map = MapServer.current();
        return map == null ? null : map.tile(level.dimension(), chunk.x, chunk.z);
    }

    /** Whether the chunk is on the map the player draws into: their own, or their team's with team knowledge. Server thread only. */
    public static boolean explored(ServerPlayer player, ResourceKey<Level> dimension, ChunkPos chunk) {
        MapServer map = MapServer.current();
        return map != null && map.explored(player, dimension, chunk.x, chunk.z);
    }

    /** Explores every chunk within {@code radius} chunks of the player over the next ticks, loading and scanning the ones without a fresh tile, then runs {@code finished} on the server thread. A new reveal for the same player cancels the running one. False when the player has no map yet. Server thread only. */
    public static boolean reveal(ServerPlayer player, int radius, Runnable finished) {
        MapServer map = MapServer.current();
        return map != null && map.reveal(player, radius, revealed -> finished.run()) != null;
    }

    /** Adds one chunk to the map the player draws into, loading and scanning it at once when its tile is missing or stale; true when the map did not have it yet. Ignored dimensions are skipped. Server thread only. */
    public static boolean explore(ServerPlayer player, ServerLevel level, ChunkPos chunk) {
        MapServer map = MapServer.current();
        return map != null && map.explore(player, level, chunk.x, chunk.z);
    }

    /** Adds a listener for stored tile changes; listeners run in registration order. */
    public static void registerTileListener(TileListener listener) {
        TILE_LISTENERS.add(listener);
    }

    /** Pins the tile of a chunk over data rules and tile providers, saved with the world; null removes the pin and scans the chunk again (at once when loaded, otherwise when next explored). A new pin is stored and sent to players at once. Server thread only. */
    public static void overrideTile(ServerLevel level, ChunkPos chunk, @Nullable ResourceLocation tile) {
        MapServer.overrideTile(level, chunk, tile);
    }

    /** The tile pinned by {@link #overrideTile}, or null. Server thread only. */
    public static @Nullable ResourceLocation tileOverride(ServerLevel level, ChunkPos chunk) {
        return TileOverrides.get(level).tile(chunk);
    }

    /** Adds a team source; the first provider that names a team for a player decides. */
    public static void registerTeamProvider(TeamProvider provider) {
        TEAM_PROVIDERS.add(provider);
    }

    /** Adds a rule for whose explored map a player hears of with server {@code sharing.hearsay} on; any rule that shares decides. The first rule replaces {@link MapSharing#TEAMMATES}. */
    public static void registerMapSharing(MapSharing sharing) {
        MAP_SHARING.add(sharing);
    }

    /** Adds a section after the ones already registered. Client side only. */
    public static void registerSection(JournalSection section) {
        SECTIONS.add(section);
    }

    /** Adds a tab shape for {@link JournalSection#tab} or replaces the one with the same id. Client side only. */
    public static void registerTabShape(TabShape shape) {
        TabShapes.register(shape);
    }

    /** Adds an overlay drawn over every map after the ones already registered. Client side only. */
    public static void registerOverlay(MapOverlay overlay) {
        OVERLAYS.add(overlay);
    }

    /** Adds a tint multiplied into every map's tiles after the ones already registered. Client side only. */
    public static void registerTileTint(TileTint tint) {
        TILE_TINTS.add(tint);
    }

    /** Sets how a tile is drawn without a resource pack file, replacing an earlier registration for the same tile; a {@code wanderers_journal/tiles} file for the tile wins over it. Applied on every resource reload, so register during client setup. Client side only. */
    public static void registerTileTextures(ResourceLocation tile, TileTextureSpec spec) {
        TILE_TEXTURES.put(tile, spec);
    }

    /** The local player's map as synced from the server. Client side only. */
    public static ClientMap clientMap() {
        return ClientMapCache.API;
    }

    /** Adds a source of photographs; with at least one source, a bestiary page unlocks by an attached photo instead of a kill. Register on both sides. */
    public static void registerPhotoSource(PhotoSource source) {
        PHOTO_SOURCES.add(source);
    }

    /** Adds a block to every bestiary page, below the built-in ones. Client side only. */
    public static void registerBestiaryField(BestiaryField field) {
        BESTIARY_FIELDS.add(field);
        BESTIARY_FIELDS.sort(Comparator.comparingInt(BestiaryField::order));
    }

    /** The merged bestiary entry of an entity type on the running server, or null when it has none or is hidden. Server side only. */
    public static @Nullable BestiaryEntry bestiaryEntry(EntityType<?> type) {
        return BestiaryCatalog.entry(EntityType.getKey(type));
    }

    /** Unlocks the bestiary page of an entity type for a player, as a kill would; false when the page is already open or the type has none. Server thread only. */
    public static boolean discover(ServerPlayer player, EntityType<?> type) {
        return BestiaryService.discover(player, type);
    }

    /** Read-only view of the entity ids whose bestiary pages a player has unlocked, in discovery order. Server thread only. */
    public static Set<ResourceLocation> discovered(ServerPlayer player) {
        return BestiaryService.discovered(player);
    }

    /** Closes the bestiary page of an entity type for a player and returns its attached photo to their inventory; false when the page was not open. Server thread only. */
    public static boolean forget(ServerPlayer player, EntityType<?> type) {
        return BestiaryService.forget(player, List.of(EntityType.getKey(type))) > 0;
    }

    /** Ids of every find in the server catalog, loaded from {@code data/<namespace>/wanderers_journal/finds}. Server side only. */
    public static Set<ResourceLocation> finds() {
        return FindFiles.current().keySet();
    }

    /** Records a find for a player, as a spyglass look or a photo would; false when it is already recorded or the catalog has no such find. Server thread only. */
    public static boolean discoverFind(ServerPlayer player, ResourceLocation find) {
        return FindService.discover(player, find);
    }

    /** Read-only view of the finds a player has recorded, in discovery order. Server thread only. */
    public static Set<ResourceLocation> foundFinds(ServerPlayer player) {
        return FindService.found(player);
    }

    /** Removes a find from a player's journal and returns its attached photo to their inventory; false when it was not recorded. Server thread only. */
    public static boolean forgetFind(ServerPlayer player, ResourceLocation find) {
        return FindService.forget(player, List.of(find)) > 0;
    }

    /** Adds a condition type for find files, replacing one with the same id; its conditions must report {@code id} as their type. Register on both sides, before data loads. */
    public static void registerFindCondition(ResourceLocation id, MapCodec<? extends FindCondition> codec) {
        FindConditions.register(id, codec);
    }

    /** Places an automatic marker and syncs it to every player allowed to see it; returns its id. Use {@link Marker#SERVER_OWNER} for world markers. A non-empty tag groups markers for later removal; when the same owner already has a marker with this tag within 8 blocks, nothing is placed and the result is null. The label is cut to {@link Marker#MAX_LABEL} characters, the tag to {@link Marker#MAX_TAG}. Server thread only. */
    public static @Nullable UUID addMarker(ServerLevel level, UUID owner, ResourceLocation type, String label, String tag, int x, int z, Visibility visibility) {
        return MarkerService.place(level, owner, type, label, tag, x, z, visibility);
    }

    /** Removes a marker and its pins; false when no marker has this id. Server thread only. */
    public static boolean removeMarker(MinecraftServer server, UUID marker) {
        return MarkerService.remove(server, marker);
    }

    /** Read-only view of every marker stored on the server. Server thread only. */
    public static Collection<Marker> markers(MinecraftServer server) {
        return Collections.unmodifiableCollection(MarkerStorage.get(server).all());
    }

    /** Adds a rule that gives blocks a marker when a matching state appears in a ticking chunk, replacing a rule with the same id; {@code blocks} is the cheap filter every block change is tested against. Rules from {@code data/<namespace>/wanderers_journal/block_markers} are asked first, then code rules in registration order; the first answer wins. */
    public static void registerBlockMarker(ResourceLocation id, BlockFilter blocks, BlockMarkerRule rule) {
        BlockMarkers.register(id, blocks, rule);
    }

    /** Gives the block at a position a server marker that goes when another block replaces it; null when it already has one, {@code markers.blocks} is off or the server is at {@code markers.blockLimit}. Server thread only. */
    public static @Nullable UUID markBlock(ServerLevel level, BlockPos pos, ResourceLocation type, String label, Visibility visibility) {
        return BlockMarkers.mark(level, pos, type, label, visibility);
    }

    /** Removes the marker of the block at a position, whoever placed it; false when it has none. Server thread only. */
    public static boolean unmarkBlock(ServerLevel level, BlockPos pos) {
        return BlockMarkers.unmark(level, pos);
    }

    /** The marker of the block at a position, or null. Server thread only. */
    public static @Nullable UUID blockMarker(ServerLevel level, BlockPos pos) {
        return BlockMarkers.marker(level, pos);
    }

    /** Tells a player the rumour of a file in {@code wanderers_journal/rumors}; its place is looked for over the next ticks and the circle appears once found. False when rumours are off, the id is unknown, the player already has this rumour or is at {@code rumors.maxActive}. Server thread only. */
    public static boolean tellRumor(ServerPlayer player, ResourceLocation rumor) {
        return RumorService.tell(player, rumor, RumorService.SearchEnd.IGNORED);
    }

    /** Removes a rumour from a player, told or still looked for; false when the player had none with this id. Server thread only. */
    public static boolean forgetRumor(ServerPlayer player, ResourceLocation rumor) {
        return RumorService.forget(player, rumor);
    }

    /** The rumours told to a player whose place was found, true places included. Server thread only. */
    public static List<Rumor> rumors(ServerPlayer player) {
        return RumorService.rumors(player);
    }

    /** Adds a rumour trigger type for the {@code triggers} of rumour files, replacing one with the same id; the codec must produce triggers whose {@link RumorTrigger#type} is {@code id}. Register before datapacks load. */
    public static void registerRumorTrigger(ResourceLocation id, MapCodec<? extends RumorTrigger> codec) {
        RumorTriggers.register(id, codec);
    }

    /** Tells the player one rumour with a trigger {@code fired} accepts, picked by weight after each trigger's chance; returns that trigger, or null when none was told. Server thread only. */
    public static @Nullable RumorTrigger fireRumorTrigger(ServerPlayer player, Predicate<RumorTrigger> fired) {
        return RumorService.fire(player, fired);
    }

    /** Sets how the world wraps around at its edge; the last registration wins. Client maps and markers use it to draw across the seam. */
    public static void registerWorldWrap(WorldWrap wrap) {
        worldWrap = wrap;
    }

    /** The registered wrap; never null, and without a registration no dimension wraps. */
    public static WorldWrap worldWrap() {
        return worldWrap;
    }

    /** Registered providers from the highest priority down. Copy-on-write: safe to iterate from any thread, never modify. */
    public static List<RegisteredTileProvider> tileProviders() {
        return TILE_PROVIDERS;
    }

    /** Registered tile listeners in registration order; copy-on-write, never modify. */
    public static List<TileListener> tileListeners() {
        return TILE_LISTENERS;
    }

    /** Registered providers in registration order; copy-on-write, never modify. */
    public static List<TeamProvider> teamProviders() {
        return TEAM_PROVIDERS;
    }

    /** The registered rules, or only {@link MapSharing#TEAMMATES} when there are none; copy-on-write, never modify. */
    public static List<MapSharing> mapSharing() {
        return MAP_SHARING.isEmpty() ? TEAMMATES_ONLY : MAP_SHARING;
    }

    /** Registered sections in registration order; copy-on-write, never modify. Client side only. */
    public static List<JournalSection> sections() {
        return SECTIONS;
    }

    /** Registered overlays in registration order, drawn first to last; copy-on-write, never modify. Client side only. */
    public static List<MapOverlay> overlays() {
        return OVERLAYS;
    }

    /** Registered tints in registration order; copy-on-write, never modify. Client side only. */
    public static List<TileTint> tileTints() {
        return TILE_TINTS;
    }

    /** Read-only view of the tile textures registered from code, by tile. Client side only. */
    public static Map<ResourceLocation, TileTextureSpec> tileTextures() {
        return Collections.unmodifiableMap(TILE_TEXTURES);
    }

    /** Registered sources in registration order; copy-on-write, never modify. */
    public static List<PhotoSource> photoSources() {
        return PHOTO_SOURCES;
    }

    /** The source that accepts a stack as its photograph, if any. */
    public static Optional<PhotoSource> photoSource(ItemStack stack) {
        for (PhotoSource source : PHOTO_SOURCES) if (source.accepts(stack)) return Optional.of(source);
        return Optional.empty();
    }

    /** Photograph {@code index} of the stack in the slot, single or piled; empty when there is none. Do not modify it. */
    public static ItemStack carriedPhoto(Inventory inventory, int slot, int index) {
        if (slot < 0 || slot >= inventory.getContainerSize()) return ItemStack.EMPTY;
        List<ItemStack> photos = carriedPhotos(inventory.getItem(slot));
        return index >= 0 && index < photos.size() ? photos.get(index) : ItemStack.EMPTY;
    }

    /** The photographs a carried stack holds, by the first source that finds any. */
    public static List<ItemStack> carriedPhotos(ItemStack stack) {
        for (PhotoSource source : PHOTO_SOURCES) {
            List<ItemStack> photos = source.photographs(stack);
            if (!photos.isEmpty()) return photos;
        }
        return List.of();
    }

    /** Takes a photograph found by {@link #carriedPhoto} out of the slot. Server side only. */
    public static ItemStack takePhoto(Inventory inventory, int slot, int index) {
        ItemStack stack = inventory.getItem(slot);
        for (PhotoSource source : PHOTO_SOURCES) {
            if (!source.photographs(stack).isEmpty()) return source.take(inventory, slot, index);
        }
        return ItemStack.EMPTY;
    }

    /** Registers data kept in the journal per owner, see {@link JournalData}. Register the same id with the same codecs on both sides during mod construction; throws when the id is taken. */
    public static <T> JournalData<T> registerJournalData(ResourceLocation id, Codec<T> codec, StreamCodec<RegistryFriendlyByteBuf, T> streamCodec, T empty) {
        JournalData<T> data = new JournalData<>(id, codec, streamCodec, empty);
        if (JOURNAL_DATA.putIfAbsent(id, data) != null) throw new IllegalArgumentException("Journal data " + id + " is already registered");
        return data;
    }

    /** Every registered journal data, in no particular order. */
    public static Collection<JournalData<?>> journalData() {
        return Collections.unmodifiableCollection(JOURNAL_DATA.values());
    }

    /** The journal data registered under the id, if any. */
    public static Optional<JournalData<?>> journalData(ResourceLocation id) {
        return Optional.ofNullable(JOURNAL_DATA.get(id));
    }

    /** The owner journal data of the player is kept under: {@code player:<uuid>}, or {@code journal:<book>} with {@code journal} knowledge; null with {@code journal} knowledge while no journal book is held. Server thread only. */
    public static @Nullable String journalOwner(ServerPlayer player) {
        return MapOwners.keeper(player);
    }

    /** Registered fields by ascending {@link BestiaryField#order}; copy-on-write, never modify. Client side only. */
    public static List<BestiaryField> bestiaryFields() {
        return BESTIARY_FIELDS;
    }

    public record RegisteredTileProvider(ResourceLocation id, int priority, TileProvider provider) {
    }
}
