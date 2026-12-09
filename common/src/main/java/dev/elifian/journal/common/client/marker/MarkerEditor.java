package dev.elifian.journal.common.client.marker;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.MapProjection;
import dev.elifian.journal.common.api.WorldWrap;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalLayout;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalTooltip;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.module.JournalModule;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.gui.WidgetClicks;
//#endif

public final class MarkerEditor {

    private static @Nullable ResourceLocation lastType;
    private static @Nullable MarkerPopup popup;
    private static @Nullable Screen owner;
    private static @Nullable MapProjection projection;
    private static Area detachedArea = Area.EMPTY;

    private MarkerEditor() {
    }

    public static void track(MapProjection frame) {
        projection = frame;
    }

    public static void open(ResourceKey<Level> dimension, int x, int z) {
        attach();
        UUID owner = Minecraft.getInstance().player.getUUID();
        ResourceLocation type = lastType == null ? MarkerTypes.all().getFirst().id() : lastType;
        WorldWrap wrap = JournalApi.worldWrap();
        JournalSounds.select();
        popup = new MarkerPopup(new Marker(UUID.randomUUID(), type, "", dimension, (int) Math.floor(wrap.wrapX(dimension, x)), (int) Math.floor(wrap.wrapZ(dimension, z)), owner, ClientMarkers.defaultVisibility(), false, ""), false);
    }

    public static void edit(Marker marker) {
        attach();
        JournalSounds.select();
        popup = new MarkerPopup(marker, true);
    }

    public static void editDetached(Marker marker, Area area) {
        projection = null;
        detachedArea = area;
        edit(marker);
    }

    static void remember(ResourceLocation type) {
        lastType = type;
    }

    public static @Nullable Marker editing() {
        return !attach() || popup == null ? null : popup.current();
    }

    public static void renderPopup(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (!attach() || popup == null) return;
        JournalLayout layout = JournalGui.layout();
        Marker marker = popup.current();
        MarkerPopup.Anchor anchor = projection == null ? new MarkerPopup.Anchor.Centred(detachedArea) : new MarkerPopup.Anchor.Point((int) Math.round(layout.artX(projection.screenXNearest(marker.x() + 0.5))), (int) Math.round(layout.artY(projection.screenYNearest(marker.z() + 0.5))));
        layout.begin(graphics);
        Component tooltip = popup.render(graphics, (int) Math.floor(layout.artX(mouseX)), (int) Math.floor(layout.artY(mouseY)), partialTick, anchor, layout.leafArt());
        layout.end(graphics);
        if (tooltip != null) JournalTooltip.render(graphics, JournalFonts.font(), tooltip, mouseX, mouseY);
    }

    public static boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!attach() || popup == null) return false;
        JournalLayout layout = JournalGui.layout();
        popup.mouseClicked(layout.artX(mouseX), layout.artY(mouseY), button);
        return true;
    }

    public static boolean mouseDragged(double mouseX, double mouseY, double dragX) {
        if (!attach() || popup == null) return false;
        JournalLayout layout = JournalGui.layout();
        return popup.mouseDragged(layout.artX(mouseX), layout.artY(mouseY), layout.artX(mouseX) - layout.artX(mouseX - dragX));
    }

    public static void mouseReleased() {
        if (attach() && popup != null) popup.mouseReleased();
    }

    public static boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!attach() || popup == null) return false;
        JournalLayout layout = JournalGui.layout();
        return popup.mouseScrolled(layout.artX(mouseX), layout.artY(mouseY), scrollX, scrollY);
    }

    public static boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!attach()) return false;
        if (popup != null) {
            popup.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
//#if MC >= 26.1
        //$$ if (!MarkerKeys.HIDE.matches(WidgetClicks.key(keyCode, scanCode, modifiers))) return false;
//#else
        if (!MarkerKeys.HIDE.matches(keyCode, scanCode)) return false;
//#endif
        ClientMarkers.toggleHidden();
        return true;
    }

    public static boolean charTyped(char codePoint, int modifiers) {
        if (!attach() || popup == null) return false;
        popup.charTyped(codePoint, modifiers);
        return true;
    }

    private static boolean attach() {
        Screen screen = Minecraft.getInstance().screen;
        if (owner != screen) {
            popup = null;
            owner = screen;
        }
        if (popup != null && (popup.closed() || !ClientModules.enabled(JournalModule.MARKERS) || !ClientMarkers.shown(popup.current()))) {
            popup = null;
        }
        return screen != null;
    }
}
