package dev.elifian.journal.common.rumor;

import dev.elifian.journal.common.api.RumorTrigger;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.marker.MarkerRules;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.s2c.RumorSyncS2CPacket;
import dev.elifian.journal.common.notice.JournalNotice;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.VillagerDataHolder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.dimension.DimensionType;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.resources.ResourceKey;
//#else
import net.minecraft.core.registries.BuiltInRegistries;
//#endif

public final class RumorService {

    private static final int CHECK_TICKS = 20;
    private static final int RESYNC_TICKS = 40;
    private static final int FAILURE_COOLDOWN_TICKS = 6000;
    private static final long DAY_TICKS = 24000L;
    private static final long NANOS_PER_MILLI = 1_000_000L;
    private static final int REACHED_DISTANCE = 48;
    private static final double MAX_OFFSET = 0.7;

    private static final ArrayDeque<Pending> PENDING = new ArrayDeque<>();
    private static final Map<UUID, Map<ResourceLocation, Integer>> FAILURES = new HashMap<>();
    private static final Map<UUID, List<RumorCircle>> SENT = new HashMap<>();
    private static boolean dirty;
    // One daemon thread shared by all searches; created lazily, used from the server thread only.
    private static @Nullable ThreadPoolExecutor worker;

    private RumorService() {
    }

    public static boolean tell(ServerPlayer player, ResourceLocation rumor, SearchEnd end) {
        RumorEntry entry = RumorFiles.current().get(rumor);
        if (entry == null || !canTell(player, rumor)) return false;
        ServerLevel level = player.server.getLevel(entry.dimension());
        if (level == null) return false;
//#if MC >= 26.1
        //$$ double scale = DimensionType.getTeleportationScale(player.level().dimensionType(), level.dimensionType());
//#else
        double scale = DimensionType.getTeleportationScale(player.serverLevel().dimensionType(), level.dimensionType());
//#endif
        int maxDistance = Math.min(entry.maxDistance().orElse(Integer.MAX_VALUE), RumorSettings.current().lookupRange());
        RumorSearch search = RumorSearch.start(level, entry.target(), Mth.floor(player.getX() * scale), Mth.floor(player.getZ() * scale), entry.minDistance(), maxDistance, worker());
        PENDING.add(new Pending(player.getUUID(), entry, search, maxDistance, end));
        return true;
    }

    public static boolean forget(ServerPlayer player, ResourceLocation rumor) {
        boolean pending = drop(job -> job.player.equals(player.getUUID()) && job.entry.id().equals(rumor)) > 0;
        boolean told = RumorStorage.get(player.server).remove(player.getUUID(), known -> known.id().equals(rumor)) > 0;
        dirty |= told;
        return pending || told;
    }

    public static int forgetAll(ServerPlayer player) {
        int count = drop(job -> job.player.equals(player.getUUID()));
        int told = RumorStorage.get(player.server).remove(player.getUUID(), rumor -> true);
        dirty |= told > 0;
        return count + told;
    }

    public static List<Rumor> rumors(ServerPlayer player) {
        return List.copyOf(RumorStorage.get(player.server).told(player.getUUID()));
    }

    public static List<ResourceLocation> pending(ServerPlayer player) {
        return PENDING.stream().filter(job -> job.player.equals(player.getUUID())).map(job -> job.entry.id()).toList();
    }

    public static void onAdvancement(ServerPlayer player, ResourceLocation advancement) {
        fire(player, trigger -> trigger instanceof RumorTriggers.OnAdvancement done && done.id().equals(advancement));
    }

    public static boolean onItemUse(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty() || player.isSpectator()) return false;
        RumorTrigger trigger = fire(player, fired -> fired instanceof RumorTriggers.OnItemUse use && use.matches(stack));
        if (!(trigger instanceof RumorTriggers.OnItemUse use) || !use.consume()) return false;
        stack.consume(1, player);
        return true;
    }

    public static void onTrade(ServerPlayer player, AbstractVillager trader) {
//#if MC >= 26.1
        //$$ Optional<ResourceLocation> profession = trader instanceof VillagerDataHolder holder ? holder.getVillagerData().profession().unwrapKey().map(ResourceKey::location) : Optional.empty();
//#else
        Optional<ResourceLocation> profession = trader instanceof VillagerDataHolder holder ? Optional.of(BuiltInRegistries.VILLAGER_PROFESSION.getKey(holder.getVillagerData().getProfession())) : Optional.empty();
//#endif
        fire(player, trigger -> trigger instanceof RumorTriggers.OnVillagerTrade trade && trade.matches(trader.getType(), profession));
    }

    public static void onLogin(ServerPlayer player) {
        send(player, visibleTo(player, MarkerRules.teams(player.server)));
    }

    public static void onLogout(ServerPlayer player) {
        drop(job -> job.player.equals(player.getUUID()));
        FAILURES.remove(player.getUUID());
        SENT.remove(player.getUUID());
    }

    public static void stop() {
        drop(job -> true);
        if (worker != null) worker.shutdownNow();
        worker = null;
        FAILURES.clear();
        SENT.clear();
        dirty = false;
    }

    public static void tick(MinecraftServer server) {
        int ticks = server.getTickCount();
        if (JournalModules.enabled(JournalModule.RUMORS)) {
            stepSearches(server);
            if (ticks % CHECK_TICKS == 0) resolve(server);
        } else {
            drop(job -> true);
        }
        if (dirty || ticks % RESYNC_TICKS == 0) resync(server);
    }

    private static ThreadPoolExecutor worker() {
        if (worker == null) {
            worker = new ThreadPoolExecutor(1, 1, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue<>(), RumorService::workerThread, new ThreadPoolExecutor.DiscardPolicy());
        }
        return worker;
    }

    private static Thread workerThread(Runnable task) {
        Thread thread = new Thread(task, "Wanderer's Journal rumour search");
        thread.setDaemon(true);
        return thread;
    }

    private static int drop(Predicate<Pending> dropped) {
        int count = 0;
        Iterator<Pending> jobs = PENDING.iterator();
        while (jobs.hasNext()) {
            Pending job = jobs.next();
            if (!dropped.test(job)) continue;
            job.search.cancel();
            jobs.remove();
            count++;
        }
        return count;
    }

    private static boolean canTell(ServerPlayer player, ResourceLocation rumor) {
        RumorSettings settings = RumorSettings.current();
        if (!JournalModules.enabled(JournalModule.RUMORS)) return false;
        RumorStorage storage = RumorStorage.get(player.server);
        UUID uuid = player.getUUID();
        if (storage.has(uuid, rumor)) return false;
        int active = storage.told(uuid).size();
        for (Pending job : PENDING) {
            if (!job.player.equals(uuid)) continue;
            if (job.entry.id().equals(rumor)) return false;
            active++;
        }
        return active < settings.maxActive();
    }

    public static @Nullable RumorTrigger fire(ServerPlayer player, Predicate<RumorTrigger> fired) {
        if (!JournalModules.enabled(JournalModule.RUMORS)) return null;
        List<RumorEntry> entries = new ArrayList<>();
        List<RumorTrigger> triggers = new ArrayList<>();
        int totalWeight = 0;
        RandomSource random = player.getRandom();
        for (RumorEntry entry : RumorFiles.current().values()) {
            RumorTrigger trigger = entry.triggers().stream().filter(fired).findFirst().orElse(null);
            if (trigger == null || random.nextFloat() >= trigger.chance() || coolingDown(player, entry.id()) || !canTell(player, entry.id())) {
                continue;
            }
            entries.add(entry);
            triggers.add(trigger);
            totalWeight += entry.weight();
        }
        if (entries.isEmpty()) return null;
        int roll = random.nextInt(totalWeight);
        for (int i = 0; i < entries.size(); i++) {
            roll -= entries.get(i).weight();
            if (roll < 0) return tell(player, entries.get(i).id(), SearchEnd.IGNORED) ? triggers.get(i) : null;
        }
        return null;
    }

    private static boolean coolingDown(ServerPlayer player, ResourceLocation rumor) {
        Integer until = FAILURES.getOrDefault(player.getUUID(), Map.of()).get(rumor);
        return until != null && player.server.getTickCount() < until;
    }

    private static void stepSearches(MinecraftServer server) {
        RumorSearch.Allowance allowance = new RumorSearch.Allowance(RumorSettings.current().lookupMillisPerTick() * NANOS_PER_MILLI);
        for (int remaining = PENDING.size(); remaining > 0 && !allowance.spent(); remaining--) {
            stepSearch(server, PENDING.poll(), allowance);
        }
    }

    private static void stepSearch(MinecraftServer server, Pending job, RumorSearch.Allowance allowance) {
        ServerPlayer player = server.getPlayerList().getPlayer(job.player);
        if (player == null) {
            job.search.cancel();
            return;
        }
        if (!job.search.step(player, allowance)) {
            PENDING.add(job);
            return;
        }
        ColumnPos found = job.search.found();
        if (found == null) {
            FAILURES.computeIfAbsent(job.player,
                    uuid -> new HashMap<>()).put(job.entry.id(), server.getTickCount() + FAILURE_COOLDOWN_TICKS);
            job.end.ended(player, job.entry, OptionalInt.empty(), job.maxDistance);
            return;
        }
        RumorStorage.get(server).add(job.player, place(server, job, found));
        dirty = true;
        JournalNotice.send(player, JournalNotice.Kind.RUMOR, Rumor.label(job.entry.label()));
        job.end.ended(player, job.entry, OptionalInt.of(job.search.foundDistance()), job.maxDistance);
    }

    private static Rumor place(MinecraftServer server, Pending job, ColumnPos found) {
        RumorEntry entry = job.entry;
        RandomSource random = RandomSource.create(job.player.getMostSignificantBits() ^ job.player.getLeastSignificantBits() ^ 31L * entry.id().hashCode() ^ ColumnPos.asLong(found.x(), found.z()));
        double angle = random.nextDouble() * Math.PI * 2.0;
        double offset = Math.sqrt(random.nextDouble()) * entry.radius() * MAX_OFFSET;
        int centerX = found.x() + (int) Math.round(Math.cos(angle) * offset);
        int centerZ = found.z() + (int) Math.round(Math.sin(angle) * offset);
        Optional<Long> expiresAt = entry.expires().map(days -> server.overworld().getGameTime() + days * DAY_TICKS);
        return new Rumor(entry.id(), job.search.level().dimension(), found.x(), found.z(), centerX, centerZ, entry.radius(), entry.marker(), entry.label(), entry.source(), entry.visibility(), expiresAt);
    }

    private static void resolve(MinecraftServer server) {
        RumorStorage storage = RumorStorage.get(server);
        if (storage.all().isEmpty()) return;
        long gameTime = server.overworld().getGameTime();
        MapServer map = MapServer.current();
        for (UUID uuid : List.copyOf(storage.all().keySet())) {
            ServerPlayer player = server.getPlayerList().getPlayer(uuid);
            String owner = map == null || player == null ? null : map.owner(player);
            dirty |= storage.remove(uuid,
                    rumor -> rumor.expired(gameTime) || player != null && reached(player, rumor) || owner != null && map.knows(owner, rumor.dimension(), SectionPos.blockToSectionCoord(rumor.x()), SectionPos.blockToSectionCoord(rumor.z()))) > 0;
        }
    }

    private static boolean reached(ServerPlayer player, Rumor rumor) {
        if (!player.level().dimension().equals(rumor.dimension())) return false;
        double dx = player.getX() - (rumor.x() + 0.5);
        double dz = player.getZ() - (rumor.z() + 0.5);
        return dx * dx + dz * dz <= REACHED_DISTANCE * REACHED_DISTANCE;
    }

    private static void resync(MinecraftServer server) {
        dirty = false;
        Function<UUID, String> teams = MarkerRules.teams(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            List<RumorCircle> visible = visibleTo(player, teams);
            if (!visible.equals(SENT.get(player.getUUID()))) send(player, visible);
        }
    }

    private static List<RumorCircle> visibleTo(ServerPlayer player, Function<UUID, String> teams) {
        if (!JournalModules.enabled(JournalModule.RUMORS)) return List.of();
        List<RumorCircle> visible = new ArrayList<>();
        RumorStorage.get(player.server).all().forEach((owner, rumors) -> {
            for (Rumor rumor : rumors) {
                if (MarkerRules.canSee(owner, rumor.visibility(), Optional.empty(), player.getUUID(), teams)) {
                    visible.add(rumor.circle(owner));
                }
            }
        });
        return visible;
    }

    private static void send(ServerPlayer player, List<RumorCircle> visible) {
        SENT.put(player.getUUID(), visible);
        NetworkProtocol.send(player, new RumorSyncS2CPacket(visible));
    }

    @FunctionalInterface
    public interface SearchEnd {

        SearchEnd IGNORED = (player, entry, distance, maxDistance) -> {};

        void ended(ServerPlayer player, RumorEntry entry, OptionalInt distance, int maxDistance);
    }

    private record Pending(UUID player, RumorEntry entry, RumorSearch search, int maxDistance, SearchEnd end) {
    }
}
