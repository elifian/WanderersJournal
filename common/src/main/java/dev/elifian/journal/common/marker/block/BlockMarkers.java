package dev.elifian.journal.common.marker.block;

import dev.elifian.journal.common.api.BlockFilter;
import dev.elifian.journal.common.api.BlockMarkerRule;
import dev.elifian.journal.common.api.BlockMarkerSpec;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerService;
import dev.elifian.journal.common.marker.MarkerSettings;
import dev.elifian.journal.common.marker.MarkerStorage;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public final class BlockMarkers {

    public static final String TAG_PREFIX = "block:";

    private static final int CHECKS_PER_PASS = 64;
    private static final List<Rule> CODE_RULES = new ArrayList<>();
    private static final Map<ResourceKey<Level>, Long2ObjectMap<ServerPlayer>> PENDING = new HashMap<>();
    private static final ArrayDeque<UUID> CHECK_QUEUE = new ArrayDeque<>();
    private static final Map<ResourceKey<Level>, LongSet> LOADED = new HashMap<>();

    private static List<Rule> fileRules = List.of();
    // Copy-on-write: rebuilt inside the synchronized register and loaded, read lock-free.
    private static volatile Rules rules = new Rules(List.of(), Map.of(), Set.of(), List.of());
    private static @Nullable ServerPlayer actor;
    private static boolean generating;

    private BlockMarkers() {
    }

    public static synchronized void register(ResourceLocation id, BlockFilter blocks, BlockMarkerRule rule) {
        CODE_RULES.removeIf(registered -> registered.id().equals(id));
        CODE_RULES.add(new Rule(id, blocks, rule));
        rebuild();
    }

    static synchronized void loaded(List<Rule> files) {
        fileRules = List.copyOf(files);
        rebuild();
    }

    private static void rebuild() {
        List<Rule> all = new ArrayList<>(fileRules);
        all.addAll(CODE_RULES);
        Map<ResourceLocation, Rule> byId = new HashMap<>();
        Set<Block> blocks = new HashSet<>();
        Set<TagKey<Block>> tags = new LinkedHashSet<>();
        for (Rule rule : all) {
            byId.putIfAbsent(rule.id(), rule);
            blocks.addAll(rule.blocks().blocks());
            tags.addAll(rule.blocks().tags());
        }
        rules = new Rules(List.copyOf(all), Map.copyOf(byId), Set.copyOf(blocks), List.copyOf(tags));
    }

    public static <T> T actingAs(ServerPlayer player, Supplier<T> use) {
        ServerPlayer previous = actor;
        actor = player;
        try {
            return use.get();
        } finally {
            actor = previous;
        }
    }

    public static void generating(Runnable postProcessing) {
        generating = true;
        try {
            postProcessing.run();
        } finally {
            generating = false;
        }
    }

    public static void changed(ServerLevel level, BlockPos pos, BlockState after) {
        if (generating || !level.getServer().isSameThread() || !JournalModules.enabled(JournalModule.BLOCK_MARKERS)) {
            return;
        }
        if (!watched(level, pos, after)) return;
        Long2ObjectMap<ServerPlayer> positions = PENDING.computeIfAbsent(level.dimension(), dimension -> new Long2ObjectOpenHashMap<>());
        long key = pos.asLong();
        if (actor != null || !positions.containsKey(key)) positions.put(key, actor);
    }

    /** Chunks load before the overworld and its marker storage exist, as Sable sub-level plots do while levels are created, so the storage is read on the next tick. */
    public static void chunkLoaded(ServerLevel level, ChunkPos pos) {
        if (!JournalModules.enabled(JournalModule.BLOCK_MARKERS)) return;
        LOADED.computeIfAbsent(level.dimension(), dimension -> new LongOpenHashSet()).add(pos.toLong());
    }

    private static boolean watched(ServerLevel level, BlockPos pos, BlockState state) {
        if (rules.relevant(state)) return true;
        MarkerStorage storage = MarkerStorage.get(level.getServer());
        if (storage.blockMarker(level.dimension(), pos) != null) return true;
        return state.is(Blocks.MOVING_PISTON) && storage.hasBlockMarkers(level.dimension());
    }

    public static void tick(MinecraftServer server) {
        if (!PENDING.isEmpty()) settle(server);
        if (!LOADED.isEmpty()) checkLoaded(server);
        int checkTicks = MarkerSettings.current().blockCheckTicks();
        if (JournalModules.enabled(JournalModule.BLOCK_MARKERS) && checkTicks > 0 && server.getTickCount() % checkTicks == 0) {
            check(server);
        }
    }

    public static void onServerStopped() {
        PENDING.clear();
        LOADED.clear();
        CHECK_QUEUE.clear();
        actor = null;
    }

    public static @Nullable UUID mark(ServerLevel level, BlockPos pos, ResourceLocation type, String label, Visibility visibility) {
        if (marker(level, pos) != null) return null;
        return place(level, pos, new BlockMark(level.getBlockState(pos).getBlock(), Optional.empty(), Marker.fitLabel(label)), Marker.SERVER_OWNER, type, visibility);
    }

    public static boolean unmark(ServerLevel level, BlockPos pos) {
        UUID marker = marker(level, pos);
        return marker != null && MarkerService.remove(level.getServer(), marker);
    }

    public static @Nullable UUID marker(ServerLevel level, BlockPos pos) {
        return MarkerStorage.get(level.getServer()).blockMarker(level.dimension(), pos);
    }

    public static String tag(BlockPos pos) {
        return TAG_PREFIX + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public static @Nullable BlockPos position(String tag) {
        if (!tag.startsWith(TAG_PREFIX)) return null;
        String[] coordinates = tag.substring(TAG_PREFIX.length()).split(",");
        if (coordinates.length != 3) return null;
        try {
            return new BlockPos(Integer.parseInt(coordinates[0]), Integer.parseInt(coordinates[1]), Integer.parseInt(coordinates[2]));
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    private static void settle(MinecraftServer server) {
        Map<ResourceKey<Level>, Long2ObjectMap<ServerPlayer>> changes = new HashMap<>(PENDING);
        PENDING.clear();
        for (ServerLevel level : server.getAllLevels()) {
            Long2ObjectMap<ServerPlayer> positions = changes.get(level.dimension());
            if (positions == null) continue;
            follow(level, positions);
            for (Long2ObjectMap.Entry<ServerPlayer> entry : positions.long2ObjectEntrySet()) {
                settle(level, BlockPos.of(entry.getLongKey()), entry.getValue());
            }
        }
    }

    private static void follow(ServerLevel level, Long2ObjectMap<ServerPlayer> positions) {
        MarkerStorage storage = MarkerStorage.get(level.getServer());
        List<Marker> moved = new ArrayList<>();
        for (long key : positions.keySet()) {
            BlockPos pos = BlockPos.of(key);
            if (!level.isLoaded(pos) || !level.getBlockState(pos).is(Blocks.MOVING_PISTON)) continue;
            if (!(level.getBlockEntity(pos) instanceof PistonMovingBlockEntity piston) || piston.isSourcePiston()) {
                continue;
            }
            UUID id = storage.blockMarker(level.dimension(), pos.relative(piston.getMovementDirection().getOpposite()));
            BlockMark mark = id == null ? null : storage.blockMark(id);
            if (mark != null && mark.block() == piston.getMovedState().getBlock()) moved.add(at(storage.get(id), pos));
        }
        Set<UUID> movedIds = new HashSet<>();
        for (Marker marker : moved) movedIds.add(marker.id());
        for (Marker marker : moved) {
            UUID crushed = storage.blockMarker(level.dimension(), position(marker.tag()));
            if (crushed != null && !movedIds.contains(crushed)) MarkerService.remove(level.getServer(), crushed);
        }
        for (Marker marker : moved) MarkerService.put(level.getServer(), marker);
    }

    private static Marker at(Marker marker, BlockPos pos) {
        return new Marker(marker.id(), marker.type(), marker.label(), marker.dim(), pos.getX(), pos.getZ(), marker.owner(), marker.visibility(), marker.automatic(), tag(pos), marker.size(), marker.angle(), marker.spaced(), marker.color(), marker.description(), marker.journal());
    }

    private static void settle(ServerLevel level, BlockPos pos, @Nullable ServerPlayer placer) {
        if (!level.isLoaded(pos)) return;
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.MOVING_PISTON)) return;
        MarkerStorage storage = MarkerStorage.get(level.getServer());
        UUID existing = storage.blockMarker(level.dimension(), pos);
        if (existing != null) {
            BlockMark mark = storage.blockMark(existing);
            if (mark != null && mark.block() == state.getBlock()) return;
            MarkerService.remove(level.getServer(), existing);
        }
        create(level, pos, state, placer);
    }

    private static void create(ServerLevel level, BlockPos pos, BlockState state, @Nullable LivingEntity placer) {
        for (Rule rule : rules.rules()) {
            if (!rule.blocks().test(state)) continue;
            BlockMarkerSpec spec = rule.rule().match(level, pos, state, placer);
            if (spec == null) continue;
            UUID owner = spec.ownedByPlacer() && placer != null ? placer.getUUID() : Marker.SERVER_OWNER;
            place(level, pos, new BlockMark(state.getBlock(), Optional.of(rule.id()), Marker.fitLabel(spec.label())), owner, spec.type(), visibility(spec, owner));
            return;
        }
    }

    private static Visibility visibility(BlockMarkerSpec spec, UUID owner) {
        if (spec.visibility() != null) return spec.visibility();
        return owner.equals(Marker.SERVER_OWNER) ? Visibility.PUBLIC : MarkerSettings.current().defaultVisibility();
    }

    private static @Nullable UUID place(ServerLevel level, BlockPos pos, BlockMark mark, UUID owner, ResourceLocation type, Visibility visibility) {
        MarkerSettings settings = MarkerSettings.current();
        MarkerStorage storage = MarkerStorage.get(level.getServer());
        if (!JournalModules.enabled(JournalModule.BLOCK_MARKERS) || storage.blockMarkerCount(owner) >= settings.blockLimit()) {
            return null;
        }
        Marker marker = new Marker(UUID.randomUUID(), type, mark.label(), level.dimension(), pos.getX(), pos.getZ(), owner, visibility, true, tag(pos));
        MarkerService.put(level.getServer(), marker);
        storage.setBlockMark(marker.id(), mark);
        return marker.id();
    }

    private static void check(MinecraftServer server) {
        MarkerStorage storage = MarkerStorage.get(server);
        if (CHECK_QUEUE.isEmpty()) CHECK_QUEUE.addAll(storage.blockMarkers());
        for (int i = 0; i < CHECKS_PER_PASS && !CHECK_QUEUE.isEmpty(); i++) check(server, storage, CHECK_QUEUE.poll());
    }

    private static void checkLoaded(MinecraftServer server) {
        MarkerStorage storage = MarkerStorage.get(server);
        for (Map.Entry<ResourceKey<Level>, LongSet> dimension : LOADED.entrySet()) {
            if (!storage.hasBlockMarkers(dimension.getKey())) continue;
            for (long chunk : dimension.getValue()) {
                for (UUID id : storage.blockMarkers(dimension.getKey(), chunk)) check(server, storage, id);
            }
        }
        LOADED.clear();
    }

    private static void check(MinecraftServer server, MarkerStorage storage, UUID id) {
        Marker marker = storage.get(id);
        BlockPos pos = marker == null ? null : position(marker.tag());
        ServerLevel level = pos == null ? null : server.getLevel(marker.dim());
        if (level == null || !level.isLoaded(pos)) return;
        BlockState state = level.getBlockState(pos);
        if (state.is(Blocks.MOVING_PISTON)) return;
        BlockMark mark = storage.blockMark(id);
        if (mark == null || mark.block() != state.getBlock()) {
            MarkerService.remove(server, id);
            return;
        }
        if (mark.rule().isEmpty()) return;
        Rule rule = rules.byId().get(mark.rule().get());
        if (rule == null || !rule.blocks().test(state)) {
            MarkerService.remove(server, id);
            return;
        }
        BlockMarkerSpec spec = rule.rule().match(level, pos, state, null);
        if (spec == null) return;
        String label = Marker.fitLabel(spec.label());
        if (label.equals(mark.label())) return;
        storage.setBlockMark(id, new BlockMark(mark.block(), mark.rule(), label));
        if (marker.label().equals(mark.label())) {
            MarkerService.put(server, marker.with(marker.type(), label, marker.visibility(), marker.size(), marker.angle(), marker.spaced(), marker.color(), marker.description()));
        }
    }

    record Rule(ResourceLocation id, BlockFilter blocks, BlockMarkerRule rule) {
    }

    private record Rules(List<Rule> rules, Map<ResourceLocation, Rule> byId, Set<Block> blocks, List<TagKey<Block>> tags) {

        boolean relevant(BlockState state) {
            if (blocks.contains(state.getBlock())) return true;
            for (int i = 0; i < tags.size(); i++) if (state.is(tags.get(i))) return true;
            return false;
        }
    }
}
