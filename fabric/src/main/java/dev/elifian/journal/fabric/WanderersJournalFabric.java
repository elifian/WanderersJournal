package dev.elifian.journal.fabric;

import dev.elifian.journal.common.JournalCommands;
import dev.elifian.journal.common.JournalLifecycle;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.item.PrismaticInkItem;
import dev.elifian.journal.common.rumor.RumorFiles;
import dev.elifian.journal.fabric.init.ModNetworks;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
//#if MC >= 26.1
//$$ import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
//$$ import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
//$$ import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
//#else
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourcePackActivationType;
//#endif

public final class WanderersJournalFabric implements ModInitializer {

    @Override
    public void onInitialize() {
        JournalLifecycle.init();
        ModNetworks.register();
        CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> JournalCommands.register(dispatcher));
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> entity instanceof LivingEntity target ? PrismaticInkItem.dye(player, target, player.getItemInHand(hand)) : InteractionResult.PASS);
//#if MC >= 26.1
        //$$ CreativeModeTabEvents.MODIFY_OUTPUT_ALL.register((tab, output) -> BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).ifPresent(key -> JournalLifecycle.fillCreativeTab(key, output::insertAfter)));
//#else
        ItemGroupEvents.MODIFY_ENTRIES_ALL.register((tab, entries) -> BuiltInRegistries.CREATIVE_MODE_TAB.getResourceKey(tab).ifPresent(key -> JournalLifecycle.fillCreativeTab(key, entries::addAfter)));
//#endif
//#if MC >= 26.1
        //$$ ResourceLoader.registerBuiltinPack(RumorFiles.VANILLA_PACK, FabricLoader.getInstance().getModContainer(WanderersJournal.MOD_ID).orElseThrow(), RumorFiles.VANILLA_PACK_TITLE, PackActivationType.DEFAULT_ENABLED);
//#else
        ResourceManagerHelper.registerBuiltinResourcePack(RumorFiles.VANILLA_PACK, FabricLoader.getInstance().getModContainer(WanderersJournal.MOD_ID).orElseThrow(), RumorFiles.VANILLA_PACK_TITLE, ResourcePackActivationType.DEFAULT_ENABLED);
//#endif
//#if MC >= 26.1
        //$$ JournalLifecycle.registerReloadListeners(ResourceLoader.get(PackType.SERVER_DATA)::registerReloadListener);
//#else
        JournalLifecycle.registerReloadListeners((id, listener) -> ResourceManagerHelper.get(PackType.SERVER_DATA).registerReloadListener(new IdentifiedReloadListener(id, listener)));
//#endif
        ServerLifecycleEvents.SERVER_STARTED.register(JournalLifecycle::started);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> JournalLifecycle.stopping());
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> JournalLifecycle.stopped());
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> {
            if (success) JournalLifecycle.datapacksReloaded(server);
        });
        ServerTickEvents.END_SERVER_TICK.register(JournalLifecycle::tick);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> JournalLifecycle.login(handler.player));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> JournalLifecycle.logout(handler.player));
        ServerLivingEntityEvents.AFTER_DEATH.register(JournalLifecycle::died);
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, origin, destination) -> JournalLifecycle.changedDimension(player));
        EntityTrackingEvents.START_TRACKING.register((target, tracker) -> JournalLifecycle.startTracking(tracker, target));
    }
}
