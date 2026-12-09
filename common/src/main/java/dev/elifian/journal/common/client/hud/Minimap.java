package dev.elifian.journal.common.client.hud;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.WorldWrap;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.map.MapRenderer;
import dev.elifian.journal.common.client.map.MapSettings;
import dev.elifian.journal.common.client.map.MapView;
import dev.elifian.journal.common.client.map.MapZoomStore;
import dev.elifian.journal.common.client.marker.QuickMarker;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.module.JournalModule;
import java.lang.ref.WeakReference;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
//#if MC >= 26.1
//#else
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.systems.RenderSystem;
//#endif

public final class Minimap {

    private static final int NO_MOUSE = -1;

    private static MapView view;
    private static boolean zoomUnsaved;
    private static WeakReference<LocalPlayer> shownPlayer = new WeakReference<>(null);
    private static boolean carriesJournal;
    private static boolean inventoryStale = true;

    private Minimap() {
    }

    public static void render(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        ClientLevel level = minecraft.level;
        MinimapEditor.unplace();
        if (!(minecraft.screen instanceof ChatScreen)) MinimapCursor.show(graphics, null);
        if (player == null || level == null || !ClientModules.enabled(JournalModule.MINIMAP)) return;
        if (player != shownPlayer.get()) enter(player, level.dimension());
        MinimapBiome.track(level, player, delta.getRealtimeDeltaTicks());
        if (!MapSettings.minimapShown || minecraft.options.hideGui) return;
        if (minecraft.screen != null && !(minecraft.screen instanceof ChatScreen)) return;
        if (MapSettings.minimapRequiresJournal && ServerJournal.present() && !carriesJournal(player)) return;
        MinimapEditor.place(minecraft, graphics.guiWidth(), graphics.guiHeight());
        int left = MinimapEditor.left();
        int top = MinimapEditor.top();
        int width = MinimapEditor.width();
        int height = MinimapEditor.height();
        if (view == null) {
            view = new MapView(level.dimension(), MapKind.MINIMAP);
            view.setScale(MapZoomStore.minimapScale(level.dimension()));
        }
        float partialTick = delta.getGameTimeDeltaPartialTick(true);
        view.setDimension(level.dimension());
        view.setArea(left + MinimapFrame.MAP_INSET, top + MinimapFrame.MAP_INSET, width - MinimapFrame.MAP_INSET * 2, height - MinimapFrame.MAP_INSET * 2);
        WorldWrap wrap = JournalApi.worldWrap();
        view.centerOn(wrap.wrapX(level.dimension(), Mth.lerp(partialTick, player.xo, player.getX())), wrap.wrapZ(level.dimension(), Mth.lerp(partialTick, player.zo, player.getZ())));
        view.tick();
        if (zoomUnsaved && view.settled()) {
            MapZoomStore.saveMinimap(level.dimension(), view.targetScale());
            zoomUnsaved = false;
        }
        MinimapFrame.page(graphics, left, top, width, height);
        MapRenderer.render(graphics, view, NO_MOUSE, NO_MOUSE, partialTick);
        MinimapFrame.ring(graphics, left, top, width, height);
        MinimapTarget.draw(graphics, JournalFonts.font(), view, player);
        MinimapBiome.draw(graphics, JournalFonts.font(), left, top, width, height);
        if (minecraft.screen instanceof ChatScreen) MinimapEditor.drawEditFrame(graphics, minecraft);
//#if MC < 26.1
        releaseDepth(graphics);
//#endif
    }

    static boolean scroll(double mouseX, double mouseY, double scrollY) {
        if (view == null || !MinimapEditor.contains(mouseX, mouseY)) return false;
        view.zoom(scrollY, view.left() + view.width() / 2.0, view.top() + view.height() / 2.0);
        zoomUnsaved = true;
        return true;
    }

    static boolean mark(double mouseX, double mouseY) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (view == null || player == null || !MinimapEditor.contains(mouseX, mouseY)) return false;
        QuickMarker.place(player, Mth.floor(view.worldX(mouseX)), Mth.floor(view.worldZ(mouseY)));
        return true;
    }

    public static void inventoryChanged(Player changed) {
        if (changed instanceof LocalPlayer) inventoryStale = true;
    }

    private static void enter(LocalPlayer player, ResourceKey<Level> dimension) {
        shownPlayer = new WeakReference<>(player);
        inventoryStale = true;
        zoomUnsaved = false;
        MinimapBiome.reset();
        if (view != null) view.zoomTo(MapZoomStore.minimapScale(dimension));
    }

    private static boolean carriesJournal(LocalPlayer player) {
        if (inventoryStale) {
            carriesJournal = !JournalItems.find(player).isEmpty();
            inventoryStale = false;
        }
        return carriesJournal;
    }

//#if MC < 26.1
    // The HUD layer stacks pose z upwards, so the minimap leaves depth above the toasts (z 800); later layers sit higher still and need no depth from it.
    private static void releaseDepth(GuiGraphics graphics) {
        graphics.flush();
        RenderSystem.clear(GlConst.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }
//#endif
}
