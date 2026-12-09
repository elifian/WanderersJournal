package dev.elifian.journal.common;

import dev.elifian.journal.common.album.Album;
import dev.elifian.journal.common.bestiary.BestiaryOverrides;
import dev.elifian.journal.common.bestiary.BestiaryService;
import dev.elifian.journal.common.bestiary.BestiaryTrigger;
import dev.elifian.journal.common.config.ServerSettings;
import dev.elifian.journal.common.config.SettingsService;
import dev.elifian.journal.common.data.JournalDataSync;
import dev.elifian.journal.common.find.FindFiles;
import dev.elifian.journal.common.find.FindService;
import dev.elifian.journal.common.item.InventoryChanged;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.item.JournalReadings;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.map.rules.MapRulesListener;
import dev.elifian.journal.common.marker.MarkerService;
import dev.elifian.journal.common.marker.block.BlockMarkerFiles;
import dev.elifian.journal.common.marker.block.BlockMarkers;
import dev.elifian.journal.common.migration.AaMigration;
import dev.elifian.journal.common.migration.AtlasStacks;
import dev.elifian.journal.common.platform.Services;
import dev.elifian.journal.common.rumor.RumorFiles;
import dev.elifian.journal.common.rumor.RumorService;
import dev.elifian.journal.common.scrap.ScrapService;
import dev.elifian.journal.common.sound.JournalSoundEvents;
import dev.elifian.journal.common.stroke.StrokeService;
import dev.elifian.journal.common.stroke.StrokeStyles;
import java.util.function.BiConsumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
//#if MC < 26.1
import dev.elifian.journal.common.compat.exposure.ExposureCompat;
//#endif
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.map.MapScanner;
//#endif

/** Server-side lifecycle shared by both loaders; loader classes only forward their events here. */
public final class JournalLifecycle {

    private static final ResourceKey<CreativeModeTab> INGREDIENTS = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("ingredients"));
    private static final ResourceKey<CreativeModeTab> TOOLS_AND_UTILITIES = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace("tools_and_utilities"));

    private JournalLifecycle() {
    }

    public static void init() {
        ServerSettings.FILE.load();
        JournalItems.register();
//#if MC >= 26.1
        //$$ MapScanner.register();
//#endif
        AtlasStacks.register();
        JournalSoundEvents.register();
        BestiaryTrigger.register();
        Album.register();
        InventoryChanged.listen(MapServer::inventoryChanged);
//#if MC < 26.1
        if (Services.PLATFORM.isModLoaded("exposure")) ExposureCompat.install();
//#endif
    }

    public static void registerReloadListeners(BiConsumer<ResourceLocation, PreparableReloadListener> registrar) {
        registrar.accept(WanderersJournal.id("bestiary_overrides"), new BestiaryOverrides());
        registrar.accept(WanderersJournal.id("finds"), new FindFiles());
        registrar.accept(WanderersJournal.id("map_rules"), new MapRulesListener());
        registrar.accept(WanderersJournal.id("block_markers"), new BlockMarkerFiles());
        registrar.accept(WanderersJournal.id("rumors"), new RumorFiles());
        registrar.accept(WanderersJournal.id("stroke_styles"), new StrokeStyles());
    }

    public static void fillCreativeTab(ResourceKey<CreativeModeTab> tab, BiConsumer<ItemStack, ItemStack> insertAfter) {
        if (tab.equals(INGREDIENTS)) {
            insertAfter.accept(new ItemStack(Items.PINK_DYE), new ItemStack(JournalItems.multiDyeItem()));
        }
        if (!tab.equals(TOOLS_AND_UTILITIES)) return;
        ItemStack journal = new ItemStack(JournalItems.journal());
        insertAfter.accept(new ItemStack(Items.WRITABLE_BOOK), journal);
        insertAfter.accept(journal, JournalItems.withCompass(journal));
    }

    public static void started(MinecraftServer server) {
        ServerSettings.FILE.refresh();
        ServerSettings.FILE.watch(server);
        MapServer.start(server);
        AaMigration.start(server);
        BestiaryService.start(server);
    }

    public static void stopping() {
        MapServer.stop();
        AaMigration.stop();
    }

    public static void stopped() {
        ServerSettings.FILE.unwatch();
        BestiaryService.stop();
        BlockMarkers.onServerStopped();
        JournalDataSync.stop();
        RumorService.stop();
        ScrapService.onServerStopped();
    }

    public static void tick(MinecraftServer server) {
        FindService.tick(server);
        MapServer.tick();
        MarkerService.tick(server);
        BlockMarkers.tick(server);
        AaMigration.tick();
        RumorService.tick(server);
        ScrapService.tick(server);
        SettingsService.tick(server);
        StrokeService.tick(server);
    }

    /** Runs after each level has written its chunks, skipped while saving is off. */
    public static void levelSaved() {
        MapServer.saveDirty();
    }

    public static void datapacksReloaded(MinecraftServer server) {
        BestiaryService.start(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) syncCatalogs(player);
    }

    public static void login(ServerPlayer player) {
        syncCatalogs(player);
        MarkerService.onLogin(player);
        RumorService.onLogin(player);
        ScrapService.onLogin(player);
        SettingsService.onLogin(player);
        StrokeService.onLogin(player);
    }

    public static void logout(ServerPlayer player) {
        FindService.logout(player.getUUID());
        JournalDataSync.logout(player);
        JournalReadings.clear(player);
        MapServer.logout(player);
        MarkerService.onLogout(player);
        RumorService.onLogout(player);
        ScrapService.onLogout(player);
        SettingsService.onLogout(player);
        StrokeService.onLogout(player);
    }

    public static void died(LivingEntity entity, DamageSource source) {
        BestiaryService.onDeath(entity, source);
        if (!(entity instanceof ServerPlayer player)) return;
        JournalReadings.clear(player);
        MarkerService.onDeath(player);
    }

    public static void changedDimension(ServerPlayer player) {
        JournalReadings.clear(player);
    }

    public static void startTracking(ServerPlayer tracker, Entity target) {
        if (target instanceof ServerPlayer player) JournalReadings.sendTo(tracker, player);
    }

    private static void syncCatalogs(ServerPlayer player) {
        BestiaryService.sync(player);
        FindService.sync(player);
        StrokeStyles.sync(player);
    }
}
