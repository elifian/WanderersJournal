package dev.elifian.journal.neoforge.client;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.ClientLifecycle;
import dev.elifian.journal.common.client.config.JournalConfigScreen;
import dev.elifian.journal.common.client.hud.Minimap;
import dev.elifian.journal.common.client.hud.MinimapEditor;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.gui.bestiary.BlockSceneRenderer;
//$$ import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
//$$ import net.neoforged.neoforge.client.event.RegisterConditionalItemModelPropertyEvent;
//$$ import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
//#else
import dev.elifian.journal.common.client.scrap.ScrapFrames;
import java.io.IOException;
import java.io.UncheckedIOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderItemInFrameEvent;
//#endif

public final class WanderersJournalNeoForgeClient {

    private WanderersJournalNeoForgeClient() {
    }

    public static void install(IEventBus modEventBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> new JournalConfigScreen(parent));
        ClientLifecycle.init();
//#if MC >= 26.1
        //$$ modEventBus.addListener(RegisterConditionalItemModelPropertyEvent.class, event -> ClientLifecycle.registerItemProperties(event::register));
//#else
        modEventBus.addListener(FMLClientSetupEvent.class, event -> event.enqueueWork(() -> ClientLifecycle.registerItemProperties(ItemProperties::register)));
//#endif
        modEventBus.addListener(RegisterKeyMappingsEvent.class, WanderersJournalNeoForgeClient::registerKeys);
//#if MC >= 26.1
        //$$ modEventBus.addListener(AddClientReloadListenersEvent.class, event -> ClientLifecycle.registerReloadListeners(event::addListener));
//#else
        modEventBus.addListener(RegisterClientReloadListenersEvent.class, event -> ClientLifecycle.registerReloadListeners((id, listener) -> event.registerReloadListener(listener)));
//#endif
//#if MC < 26.1
        modEventBus.addListener(RegisterShadersEvent.class, WanderersJournalNeoForgeClient::registerShaders);
//#endif
//#if MC >= 26.1
        //$$ modEventBus.addListener(RegisterPictureInPictureRenderersEvent.class, event -> event.register(BlockSceneRenderer.State.class, BlockSceneRenderer::new));
//#endif
//#if MC >= 26.1
        //$$ modEventBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelow(VanillaGuiLayers.SCOREBOARD_SIDEBAR, WanderersJournal.id("minimap"), Minimap::render));
//#else
        modEventBus.addListener(RegisterGuiLayersEvent.class, event -> event.registerBelow(VanillaGuiLayers.DEBUG_OVERLAY, WanderersJournal.id("minimap"), Minimap::render));
//#endif
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> ClientLifecycle.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingIn.class, event -> ClientLifecycle.login());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> ClientLifecycle.logout());
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonPressed.Pre.class,
                event -> cancelIf(event, MinimapEditor.mousePressed(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getButton())));
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseScrolled.Pre.class,
                event -> cancelIf(event, MinimapEditor.mouseScrolled(event.getScreen(), event.getMouseX(), event.getMouseY(), event.getScrollDeltaY())));
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseDragged.Pre.class,
                event -> cancelIf(event, MinimapEditor.mouseDragged(event.getScreen(), event.getMouseX(), event.getMouseY())));
        NeoForge.EVENT_BUS.addListener(ScreenEvent.MouseButtonReleased.Pre.class,
                event -> cancelIf(event, MinimapEditor.mouseReleased(event.getScreen(), event.getButton())));
//#if MC < 26.1
        NeoForge.EVENT_BUS.addListener(RenderItemInFrameEvent.class, event -> cancelIf(event, ScrapFrames.render(event.getItemFrameEntity(), event.getItemStack(), event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight())));
//#endif
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        for (KeyMapping key : ClientLifecycle.KEY_MAPPINGS) event.register(key);
    }

    private static void cancelIf(ICancellableEvent event, boolean consumed) {
        if (consumed) event.setCanceled(true);
    }

//#if MC < 26.1
    private static void registerShaders(RegisterShadersEvent event) {
        try {
            ClientLifecycle.registerShaders((id, format, onLoad) -> event.registerShader(new ShaderInstance(event.getResourceProvider(), id, format), onLoad));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
//#endif
}
