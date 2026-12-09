package dev.elifian.journal.common.find;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.PhotoView;
import dev.elifian.journal.common.api.Sight;
import dev.elifian.journal.common.catalog.CatalogSync;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.FindAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.FindDetachC2SPacket;
import dev.elifian.journal.common.network.s2c.CatalogPhoto;
import dev.elifian.journal.common.network.s2c.FindDataS2CPacket;
import dev.elifian.journal.common.network.s2c.FindProgressS2CPacket;
import dev.elifian.journal.common.network.s2c.FindSightS2CPacket;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public final class FindService {

    private static final Map<UUID, Scan> SCANS = new HashMap<>();

    private FindService() {
    }

    private record Scan(ResourceLocation find, int ticks) {
    }

    public static void sync(ServerPlayer player) {
        CatalogSync.sendEntries(player, FindFiles.current().values(), FindDataS2CPacket::new);
        sendProgress(player);
    }

    private static void sendProgress(ServerPlayer player) {
        FindStorage storage = FindStorage.get(player.server);
        NetworkProtocol.send(player, new FindProgressS2CPacket(true, List.copyOf(storage.found(player.getUUID())), CatalogPhoto.of(storage.photos(player.getUUID())), List.of()));
    }

    public static void tick(MinecraftServer server) {
        if (!JournalModules.enabled(JournalModule.FINDS) || FindFiles.current().isEmpty()) {
            for (UUID id : SCANS.keySet()) {
                ServerPlayer player = server.getPlayerList().getPlayer(id);
                if (player != null) NetworkProtocol.send(player, FindSightS2CPacket.none());
            }
            SCANS.clear();
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) scan(player);
    }

    public static void logout(UUID player) {
        SCANS.remove(player);
    }

    private static void scan(ServerPlayer player) {
        FindEntry sighted = player.isScoping() ? sighted(player) : null;
        if (sighted == null) {
            if (SCANS.remove(player.getUUID()) != null) NetworkProtocol.send(player, FindSightS2CPacket.none());
            return;
        }
        Scan previous = SCANS.get(player.getUUID());
        if (previous == null || !previous.find().equals(sighted.id())) {
            NetworkProtocol.send(player, new FindSightS2CPacket(Optional.of(sighted.id()), FindSettings.current().scanTicks()));
        }
        int ticks = previous != null && previous.find().equals(sighted.id()) ? previous.ticks() + 1 : 1;
        SCANS.put(player.getUUID(), new Scan(sighted.id(), ticks));
        if (ticks == FindSettings.current().scanTicks()) discover(player, sighted);
    }

    private static @Nullable FindEntry sighted(ServerPlayer player) {
        Set<ResourceLocation> found = FindStorage.get(player.server).found(player.getUUID());
        List<FindEntry> unfound = new ArrayList<>();
        List<FindEntry> blocks = new ArrayList<>();
        boolean creatures = false;
        for (FindEntry entry : FindFiles.current().values()) {
            if (found.contains(entry.id())) continue;
            unfound.add(entry);
            if (!entry.blocks().isEmpty()) blocks.add(entry);
            if (!entry.entities().isEmpty()) creatures = true;
        }
//#if MC >= 26.1
        //$$ ServerLevel level = player.level();
//#else
        ServerLevel level = player.serverLevel();
//#endif
        Vec3 eye = player.getEyePosition();
        Vec3 view = player.getViewVector(1.0f);
        Set<FindEntry> seen = new HashSet<>();
        BlockPos stop = FindPhotos.ray(level, eye, view, blocks, seen, pos -> Sight.now(level, pos));
        for (FindEntry entry : blocks) if (seen.contains(entry)) return entry;
        FindEntry creature = creatures ? sightedEntity(player, unfound, eye, view, stop == null ? FindPhotos.RANGE : Math.sqrt(stop.distToCenterSqr(eye))) : null;
        if (creature != null || stop == null) return creature;
        Sight sight = Sight.now(level, stop);
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (FindEntry entry : unfound) {
            if ((entry.place() || inStructure(level, registry, entry, stop)) && entry.allows(sight)) return entry;
        }
        return null;
    }

    private static @Nullable FindEntry sightedEntity(ServerPlayer player, List<FindEntry> unfound, Vec3 eye, Vec3 view, double reach) {
        Vec3 end = eye.add(view.scale(reach));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eye, end, player.getBoundingBox().expandTowards(view.scale(reach)).inflate(1.0), entity -> !entity.isSpectator(), reach * reach);
        if (hit == null) return null;
        Entity entity = hit.getEntity();
        Sight sight = Sight.now(player.level(), entity.blockPosition());
        for (FindEntry entry : unfound) if (entry.matches(entity.getType()) && entry.allows(sight)) return entry;
        return null;
    }

    private static boolean inStructure(ServerLevel level, Registry<Structure> registry, FindEntry entry, BlockPos pos) {
        for (ResourceLocation id : entry.structures()) {
//#if MC >= 26.1
            //$$ Structure structure = registry.getValue(id);
//#else
            Structure structure = registry.get(id);
//#endif
//#if MC >= 26.3
            //$$ if (structure != null && level.structureManager().getStructureWithPieceAt(pos.getX(), pos.getY(), pos.getZ(), structure).isValid()) {
//#else
            if (structure != null && level.structureManager().getStructureWithPieceAt(pos, structure).isValid()) {
//#endif
                return true;
            }
        }
        return false;
    }

    public static boolean discover(ServerPlayer player, ResourceLocation find) {
        FindEntry entry = FindFiles.current().get(find);
        return entry != null && discover(player, entry);
    }

    private static boolean discover(ServerPlayer player, FindEntry entry) {
        if (!JournalModules.enabled(JournalModule.FINDS) || !FindStorage.get(player.server).discover(player.getUUID(), entry.id())) {
            return false;
        }
        NetworkProtocol.send(player, new FindProgressS2CPacket(false, List.of(entry.id()), List.of(), List.of()));
        return true;
    }

    public static int forget(ServerPlayer player, Collection<ResourceLocation> finds) {
        FindStorage storage = FindStorage.get(player.server);
        return CatalogSync.forget(player, finds, find -> storage.forget(player.getUUID(), find), find -> storage.detach(player.getUUID(), find), FindService::sendProgress);
    }

    public static Set<ResourceLocation> found(ServerPlayer player) {
        return Collections.unmodifiableSet(FindStorage.get(player.server).found(player.getUUID()));
    }

    public static void attach(ServerPlayer player, FindAttachC2SPacket request) {
        FindEntry entry = FindFiles.current().get(request.find());
        if (entry == null) return;
        ItemStack photo = CatalogSync.attach(player, request.slot(), request.index(), shown -> depicts(player, entry, shown),
                stack -> FindStorage.get(player.server).attach(player.getUUID(), entry.id(), stack));
        if (photo.isEmpty()) return;
        NetworkProtocol.send(player, new FindProgressS2CPacket(false, List.of(entry.id()), List.of(new CatalogPhoto(entry.id(), photo)), List.of()));
    }

    private static boolean depicts(ServerPlayer player, FindEntry entry, ItemStack shown) {
        Optional<PhotoView> view = JournalApi.photoSource(shown).flatMap(source -> source.view(shown));
        return view.isPresent() && FindPhotos.depicts(entry, view.get(), player.server.getLevel(ResourceKey.create(Registries.DIMENSION, view.get().dimension())), player.server.registryAccess());
    }

    public static void detach(ServerPlayer player, FindDetachC2SPacket request) {
        ItemStack photo = FindStorage.get(player.server).detach(player.getUUID(), request.find());
        if (CatalogSync.giveBack(player, photo)) {
            NetworkProtocol.send(player, new FindProgressS2CPacket(false, List.of(), List.of(), List.of(request.find())));
        }
    }

    public static Component name(FindEntry entry) {
        if (entry.name().isPresent()) return Component.translatable(entry.name().get());
        if (!entry.blocks().isEmpty() && !entry.blocks().getFirst().tag()) {
            return Component.translatable(entry.blocks().getFirst().id().toLanguageKey("block"));
        }
        return Component.translatable(entry.id().toLanguageKey("find"));
    }
}
