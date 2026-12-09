package dev.elifian.journal.neoforge;

import dev.elifian.journal.common.JournalCommands;
import dev.elifian.journal.common.JournalLifecycle;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.datagen.JournalDatagen;
import dev.elifian.journal.common.item.PrismaticInkItem;
import dev.elifian.journal.common.rumor.RumorFiles;
import dev.elifian.journal.neoforge.client.WanderersJournalNeoForgeClient;
import dev.elifian.journal.neoforge.init.ModNetworks;
import dev.elifian.journal.neoforge.platform.NeoForgeRegistryHelper;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
//#if MC >= 26.3
//$$ import dev.elifian.journal.common.item.JournalRecipes;
//$$ import net.neoforged.neoforge.data.event.GatherDataRegistryEntriesEvent;
//#endif
//#if MC >= 26.1
//$$ import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
//$$ import net.neoforged.neoforge.resource.JarContentsPackResources;
//#else
import java.nio.file.Path;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import dev.elifian.journal.common.compat.sable.SableCompat;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
//#endif

@Mod(WanderersJournal.MOD_ID)
public final class WanderersJournalNeoForge {

    public WanderersJournalNeoForge(IEventBus modEventBus, ModContainer container) {
        JournalLifecycle.init();
        modEventBus.addListener(RegisterEvent.class, NeoForgeRegistryHelper::register);
        ModNetworks.register(modEventBus);
        modEventBus.addListener(BuildCreativeModeTabContentsEvent.class, WanderersJournalNeoForge::fillCreativeTab);
        modEventBus.addListener(AddPackFindersEvent.class, WanderersJournalNeoForge::addRumorPack);
//#if MC >= 26.1
        //$$ modEventBus.addListener(GatherDataEvent.Client.class, event -> JournalDatagen.addProviders(event.getGenerator().getPackOutput(), event.getLookupProvider(), event::addProvider));
//#else
        modEventBus.addListener(GatherDataEvent.class, event -> JournalDatagen.addProviders(event.getGenerator().getPackOutput(), event.getLookupProvider(), event::addProvider));
//#endif
//#if MC >= 26.3
        //$$ modEventBus.addListener(GatherDataRegistryEntriesEvent.class, event -> event.recipe(JournalRecipes::new));
//#endif
//#if MC >= 26.1
        //$$ NeoForge.EVENT_BUS.addListener(AddServerReloadListenersEvent.class, event -> JournalLifecycle.registerReloadListeners(event::addListener));
//#else
        NeoForge.EVENT_BUS.addListener(AddReloadListenerEvent.class, event -> JournalLifecycle.registerReloadListeners((id, listener) -> event.addListener(listener)));
//#endif
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, event -> JournalCommands.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, event -> JournalLifecycle.started(event.getServer()));
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, event -> JournalLifecycle.stopping());
        NeoForge.EVENT_BUS.addListener(ServerStoppedEvent.class, event -> JournalLifecycle.stopped());
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> JournalLifecycle.tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener(LevelEvent.Save.class, event -> JournalLifecycle.levelSaved());
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, WanderersJournalNeoForge::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class,
                event -> JournalLifecycle.login((ServerPlayer) event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedOutEvent.class,
                event -> JournalLifecycle.logout((ServerPlayer) event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerChangedDimensionEvent.class,
                event -> JournalLifecycle.changedDimension((ServerPlayer) event.getEntity()));
        NeoForge.EVENT_BUS.addListener(PlayerEvent.StartTracking.class,
                event -> JournalLifecycle.startTracking((ServerPlayer) event.getEntity(), event.getTarget()));
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, LivingDeathEvent.class,
                event -> JournalLifecycle.died(event.getEntity(), event.getSource()));
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class, WanderersJournalNeoForge::dyeWithPrismaticInk);
//#if MC < 26.1
        if (ModList.get().isLoaded("sable")) SableCompat.install();
//#endif

        if (FMLEnvironment.dist == Dist.CLIENT) WanderersJournalNeoForgeClient.install(modEventBus, container);
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) JournalLifecycle.datapacksReloaded(event.getPlayerList().getServer());
    }

    private static void fillCreativeTab(BuildCreativeModeTabContentsEvent event) {
        JournalLifecycle.fillCreativeTab(event.getTabKey(),
                (after, stack) -> event.insertAfter(after, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS));
    }

    private static void dyeWithPrismaticInk(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof LivingEntity target)) return;
        InteractionResult result = PrismaticInkItem.dye(event.getEntity(), target, event.getItemStack());
        if (result == InteractionResult.PASS) return;
        event.setCancellationResult(result);
        event.setCanceled(true);
    }

    private static void addRumorPack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;
        PackLocationInfo location = new PackLocationInfo(RumorFiles.VANILLA_PACK.toString(), RumorFiles.VANILLA_PACK_TITLE, PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(location, rumorPackResources(), PackType.SERVER_DATA, new PackSelectionConfig(false, Pack.Position.TOP, false));
        event.addRepositorySource(packs -> packs.accept(pack));
    }

//#if MC >= 26.1
    //$$ private static Pack.ResourcesSupplier rumorPackResources() {
        //$$ return new JarContentsPackResources.JarContentsResourcesSupplier(ModList.get().getModFileById(WanderersJournal.MOD_ID).getFile().getContents(), RumorFiles.VANILLA_PACK_PATH);
    //$$ }
//#else
    private static Pack.ResourcesSupplier rumorPackResources() {
        Path root = ModList.get().getModFileById(WanderersJournal.MOD_ID).getFile().findResource(RumorFiles.VANILLA_PACK_PATH);
        return BuiltInPackSource.fromName(info -> new PathPackResources(info, root));
    }
//#endif
}
