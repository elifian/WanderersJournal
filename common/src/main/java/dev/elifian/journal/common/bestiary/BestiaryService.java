package dev.elifian.journal.common.bestiary;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.catalog.CatalogSync;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.c2s.BestiaryAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.BestiaryDetachC2SPacket;
import dev.elifian.journal.common.network.s2c.BestiaryDataS2CPacket;
import dev.elifian.journal.common.network.s2c.BestiaryProgressS2CPacket;
import dev.elifian.journal.common.network.s2c.CatalogPhoto;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.util.ProblemReporter;
//$$ import net.minecraft.world.level.storage.TagValueOutput;
//#endif

public final class BestiaryService {

    private static final Set<String> LOOK_KEYS = Set.of("variant", "Variant", "Type", "VillagerData", "Color", "CollarColor", "RabbitType", "MainGene", "HiddenGene", "Size", "HasLeftHorn", "HasRightHorn", "Sheared", "Pumpkin", "PuffState");

    private BestiaryService() {
    }

    public static void start(MinecraftServer server) {
        BestiaryCatalog.set(BestiaryBuilder.build(server, BestiaryOverrides.current()));
    }

    public static void stop() {
        BestiaryCatalog.set(Map.of());
    }

    public static void sync(ServerPlayer player) {
        CatalogSync.sendEntries(player, BestiaryCatalog.entries().values(), BestiaryDataS2CPacket::new);
        sendProgress(player);
    }

    private static void sendProgress(ServerPlayer player) {
        PlayerBestiary journal = BestiaryStorage.get(player.server).journal(player.getUUID());
        List<BestiaryProgressS2CPacket.Look> looks = new ArrayList<>();
        journal.looks.forEach((entity, tag) -> looks.add(new BestiaryProgressS2CPacket.Look(entity, tag)));
        NetworkProtocol.send(player, new BestiaryProgressS2CPacket(true, List.copyOf(journal.discovered), CatalogPhoto.of(journal.photos), List.of(), looks));
    }

    public static void onDeath(LivingEntity victim, DamageSource source) {
        if (!JournalApi.photoSources().isEmpty()) return;
        ServerPlayer player = killer(source.getEntity());
        if (player != null) discover(player, victim.getType(), victim);
    }

    public static boolean discover(ServerPlayer player, EntityType<?> type) {
        return discover(player, type, null);
    }

    private static boolean discover(ServerPlayer player, EntityType<?> type, @Nullable Entity victim) {
        ResourceLocation entity = EntityType.getKey(type);
        if (!JournalModules.enabled(JournalModule.BESTIARY) || BestiaryCatalog.entry(entity) == null) return false;
        BestiaryStorage storage = BestiaryStorage.get(player.server);
        CompoundTag look = victim == null || storage.remembers(player.getUUID(), entity) ? new CompoundTag() : look(victim);
        List<BestiaryProgressS2CPacket.Look> looks = look.isEmpty() ? List.of() : List.of(new BestiaryProgressS2CPacket.Look(entity, look));
        if (!storage.discover(player.getUUID(), entity, look)) {
            if (storage.remember(player.getUUID(), entity, look)) {
                NetworkProtocol.send(player, BestiaryProgressS2CPacket.added(List.of(), List.of(), looks));
            }
            return false;
        }
        NetworkProtocol.send(player, BestiaryProgressS2CPacket.added(List.of(entity), List.of(), looks));
        triggerDiscovered(player, type);
        return true;
    }

    public static int forget(ServerPlayer player, Collection<ResourceLocation> entities) {
        BestiaryStorage storage = BestiaryStorage.get(player.server);
        return CatalogSync.forget(player, entities, entity -> storage.forget(player.getUUID(), entity), entity -> storage.detach(player.getUUID(), entity), BestiaryService::sendProgress);
    }

    private static CompoundTag look(Entity victim) {
//#if MC >= 26.1
        //$$ CompoundTag saved = saved(victim);
//#else
        CompoundTag saved = victim.saveWithoutId(new CompoundTag());
//#endif
        CompoundTag look = new CompoundTag();
        for (String key : LOOK_KEYS) {
            Tag value = saved.get(key);
            if (value != null) look.put(key, value);
        }
        return look;
    }

    public static Set<ResourceLocation> discovered(ServerPlayer player) {
        return Collections.unmodifiableSet(BestiaryStorage.get(player.server).journal(player.getUUID()).discovered);
    }

    public static void attach(ServerPlayer player, BestiaryAttachC2SPacket request) {
        ResourceLocation entity = request.entity();
        if (BestiaryCatalog.entry(entity) == null) return;
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(entity);
        ItemStack photo = CatalogSync.attach(player, request.slot(), request.index(), shown -> depicts(shown, type),
                stack -> BestiaryStorage.get(player.server).attach(player.getUUID(), entity, stack));
        if (photo.isEmpty()) return;
        NetworkProtocol.send(player, BestiaryProgressS2CPacket.added(List.of(entity), List.of(new CatalogPhoto(entity, photo)), List.of()));
        triggerDiscovered(player, type);
    }

    public static void detach(ServerPlayer player, BestiaryDetachC2SPacket request) {
        ItemStack photo = BestiaryStorage.get(player.server).detach(player.getUUID(), request.entity());
        if (CatalogSync.giveBack(player, photo)) {
            NetworkProtocol.send(player, BestiaryProgressS2CPacket.detached(request.entity()));
        }
    }

    private static void triggerDiscovered(ServerPlayer player, EntityType<?> type) {
        BestiaryTrigger.DISCOVERED.trigger(player, type, discovered(player).size());
    }

    private static ServerPlayer killer(Entity attacker) {
        if (attacker instanceof ServerPlayer player) return player;
        if (attacker instanceof OwnableEntity pet && pet.getOwner() instanceof ServerPlayer owner) return owner;
        return null;
    }

    private static boolean depicts(ItemStack stack, EntityType<?> type) {
        return JournalApi.photoSource(stack).filter(source -> source.depicted(stack).contains(type)).isPresent();
    }

//#if MC >= 26.1
//$$
    //$$ private static CompoundTag saved(Entity victim) {
        //$$ TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, victim.registryAccess());
        //$$ victim.saveWithoutId(output);
        //$$ return output.buildResult();
    //$$ }
//#endif
}
