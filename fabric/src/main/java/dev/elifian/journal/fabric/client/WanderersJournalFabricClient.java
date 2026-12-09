package dev.elifian.journal.fabric.client;

import dev.elifian.journal.common.client.ClientLifecycle;
import dev.elifian.journal.common.client.hud.MinimapEditor;
import dev.elifian.journal.common.network.ClientPayloads;
import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.fabric.init.ModNetworks;
import dev.elifian.journal.fabric.init.ProtocolCheck;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientLoginNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.packs.PackType;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.gui.bestiary.BlockSceneRenderer;
//$$ import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
//$$ import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
//#else
import dev.elifian.journal.fabric.IdentifiedReloadListener;
import net.fabricmc.fabric.api.client.rendering.v1.CoreShaderRegistrationCallback;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.minecraft.client.renderer.item.ItemProperties;
//#endif
//#if MC >= 26.4
//$$ import net.minecraft.client.core.registries.BuiltInClientRegistries;
//$$ import net.minecraft.core.Registry;
//#elseif MC >= 26.1
//$$ import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
//#endif

public final class WanderersJournalFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientLifecycle.init();
        for (CustomPacketPayload.Type<?> type : ModNetworks.clientbound()) receive(type);
        ClientLoginNetworking.registerGlobalReceiver(ProtocolCheck.CHANNEL,
                (client, handler, query, listeners) -> CompletableFuture.completedFuture(PacketByteBufs.create().writeUtf(NetworkProtocol.VERSION)));
        for (KeyMapping key : ClientLifecycle.KEY_MAPPINGS) KeyBindingHelper.registerKeyBinding(key);
//#if MC >= 26.1
        //$$ ClientLifecycle.registerReloadListeners(ResourceLoader.get(PackType.CLIENT_RESOURCES)::registerReloadListener);
//#else
        ClientLifecycle.registerReloadListeners((id, listener) -> ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new IdentifiedReloadListener(id, listener)));
//#endif
//#if MC < 26.1
        CoreShaderRegistrationCallback.EVENT.register(context -> ClientLifecycle.registerShaders(context::register));
//#endif
//#if MC >= 26.4
        //$$ ClientLifecycle.registerItemProperties((id, property) -> Registry.register(BuiltInClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, id, property));
//#elseif MC >= 26.1
        //$$ ClientLifecycle.registerItemProperties(ConditionalItemModelProperties.ID_MAPPER::put);
//#else
        ClientLifecycle.registerItemProperties(ItemProperties::register);
//#endif
//#if MC >= 26.2
        //$$ PictureInPictureRendererRegistry.register(context -> new BlockSceneRenderer());
//#elseif MC >= 26.1
        //$$ PictureInPictureRendererRegistry.register(context -> new BlockSceneRenderer(context.bufferSource()));
//#endif
        ClientTickEvents.END_CLIENT_TICK.register(ClientLifecycle::tick);
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> ClientLifecycle.login());
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientLifecycle.logout());
        ScreenEvents.AFTER_INIT.register(WanderersJournalFabricClient::listenMinimapMouse);
    }

    private static <T extends CustomPacketPayload> void receive(CustomPacketPayload.Type<T> type) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> ClientPayloads.accept(payload));
    }

    private static void listenMinimapMouse(Minecraft client, Screen screen, int width, int height) {
//#if MC >= 26.1
        //$$ ScreenMouseEvents.allowMouseClick(screen).register((current, event) -> !MinimapEditor.mousePressed(current, event.x(), event.y(), event.button()));
//#else
        ScreenMouseEvents.allowMouseClick(screen).register((current, mouseX, mouseY, button) -> !MinimapEditor.mousePressed(current, mouseX, mouseY, button));
//#endif
        ScreenMouseEvents.allowMouseScroll(screen).register((current, mouseX, mouseY, horizontal, vertical) -> !MinimapEditor.mouseScrolled(current, mouseX, mouseY, vertical));
//#if MC >= 26.1
        //$$ ScreenMouseEvents.allowMouseRelease(screen).register((current, event) -> !MinimapEditor.mouseReleased(current, event.button()));
//#else
        ScreenMouseEvents.allowMouseRelease(screen).register((current, mouseX, mouseY, button) -> !MinimapEditor.mouseReleased(current, button));
//#endif
    }
}
