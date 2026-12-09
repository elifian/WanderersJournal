package dev.elifian.journal.common.client.scrap;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.WorldWrap;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.JournalTooltip;
import dev.elifian.journal.common.client.gui.MapTool;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.hotkey.Hotkey;
import dev.elifian.journal.common.client.hotkey.Hotkeys;
import dev.elifian.journal.common.client.map.MapRenderer;
import dev.elifian.journal.common.client.map.MapView;
import dev.elifian.journal.common.client.stroke.Pen;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.scrap.ScrapArea;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.util.ARGB;
//#else
import net.minecraft.util.FastColor;
//#endif

public final class Scissors implements MapTool {

    private static final NineSlice SELECTION = NineSlice.art("scrap/selection", 12, 4, NineSlice.Fill.TILE);
    private static final int LABEL_GAP = 2;
    private boolean active;
    private boolean dragging;
    private int anchorX;
    private int anchorZ;
    private @Nullable ScrapArea selection;

    @Override
    public ResourceLocation icon() {
        return JournalSprites.SCISSORS;
    }

    @Override
    public Hotkey hotkey() {
        return Hotkeys.SCISSORS;
    }

    @Override
    public Component label() {
        return WanderersJournal.text(active ? "map.scissors.active" : "map.scissors");
    }

    @Override
    public boolean available() {
        return ClientModules.enabled(JournalModule.SCRAPS);
    }

    @Override
    public boolean active() {
        return active;
    }

    @Override
    public void toggle() {
        JournalSounds.toggle();
        active = !active;
        close();
    }

    @Override
    public void stop() {
        active = false;
        close();
    }

    @Override
    public void close() {
        dragging = false;
        selection = null;
    }

    @Override
    public boolean mouseClicked(MapView view, double mouseX, double mouseY, int button) {
        if (!active || Pen.panning()) return false;
        if (button == InputConstants.MOUSE_BUTTON_RIGHT && selection != null) {
            cancel();
            return true;
        }
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        if (hovered(view, mouseX, mouseY)) {
            tear();
            return true;
        }
        dragging = true;
        anchorX = Mth.floor(view.worldX(mouseX));
        anchorZ = Mth.floor(view.worldZ(mouseY));
        selection = area(view.dimension(), anchorX, anchorZ);
        return true;
    }

    @Override
    public boolean mouseDragged(MapView view, double mouseX, double mouseY) {
        if (!dragging) return false;
        selection = area(view.dimension(), Mth.floor(view.worldX(mouseX)), Mth.floor(view.worldZ(mouseY)));
        return true;
    }

    @Override
    public boolean mouseReleased(int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !dragging) return false;
        dragging = false;
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!active) return false;
        if ((keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) && selection != null && !dragging) {
            tear();
            return true;
        }
        if (keyCode != InputConstants.KEY_ESCAPE) return false;
        if (selection != null) cancel();
        else toggle();
        return true;
    }

    @Override
    public @Nullable Component tooltip(MapView view, int mouseX, int mouseY) {
        if (!hovered(view, mouseX, mouseY)) return null;
        if (blocked(selection)) return WanderersJournal.text("map.scissors.torn");
        return WanderersJournal.text("map.scissors.confirm", selection.width(), selection.height());
    }

    @Override
    public void renderOnMap(GuiGraphics graphics, MapView view) {
        ScrapArea area = selection;
        if (area == null || !area.dimension().equals(view.dimension())) return;
        float left = (float) view.screenX(area.x());
        float top = (float) view.screenY(area.z());
        float right = (float) view.screenX(area.x() + area.width());
        float bottom = (float) view.screenY(area.z() + area.height());
        int color = blocked(area) ? ScrapClientSettings.blockedColor : ScrapClientSettings.selectionColor;
        JournalGui.scissor(graphics, view.left(), view.top(), view.left() + view.width(), view.top() + view.height());
//#if MC >= 26.1
        //$$ graphics.fill(Mth.floor(left), Mth.floor(top), Mth.ceil(right), Mth.ceil(bottom), ARGB.color(Math.round(ScrapClientSettings.selectionFill * 255.0f), color));
//#else
        graphics.fill(Mth.floor(left), Mth.floor(top), Mth.ceil(right), Mth.ceil(bottom), FastColor.ARGB32.color(Math.round(ScrapClientSettings.selectionFill * 255.0f), color));
//#endif
        float edge = 2.0f * SELECTION.borderWidth();
        float width = Math.max(right - left, edge);
        float height = Math.max(bottom - top, edge);
        JournalSprites.shade(graphics, (color >> 16 & 0xFF) / 255.0f, (color >> 8 & 0xFF) / 255.0f, (color & 0xFF) / 255.0f, 1.0f);
        SELECTION.draw(graphics, (left + right - width) / 2.0f, (top + bottom - height) / 2.0f, width, height, 1.0f);
        JournalSprites.unshade(graphics);
        JournalTooltip.label(graphics, JournalFonts.font(), WanderersJournal.text("map.scissors.size", area.width(), area.height()), Mth.floor(left), Mth.ceil(bottom) + LABEL_GAP, false);
        graphics.disableScissor();
    }

    private boolean hovered(MapView view, double mouseX, double mouseY) {
        if (dragging || selection == null || !selection.dimension().equals(view.dimension())) return false;
        return selection.contains(Mth.floor(view.worldX(mouseX)), Mth.floor(view.worldZ(mouseY)));
    }

    private void cancel() {
        JournalSounds.cancel();
        close();
    }

    private void tear() {
        ScrapArea area = wrapped(selection);
        if (ClientScraps.torn(area)) {
            JournalSounds.cancel();
            return;
        }
        close();
        JournalSounds.place();
        ClientScraps.tear(area);
    }

    private static boolean blocked(ScrapArea area) {
        return ClientScraps.torn(wrapped(area));
    }

    private static ScrapArea wrapped(ScrapArea area) {
        WorldWrap wrap = JournalApi.worldWrap();
        int x = Mth.floor(wrap.wrapX(area.dimension(), area.x() + 0.5));
        int z = Mth.floor(wrap.wrapZ(area.dimension(), area.z() + 0.5));
        return new ScrapArea(area.dimension(), x, z, area.width(), area.height());
    }

    private ScrapArea area(ResourceKey<Level> dimension, int cornerX, int cornerZ) {
        int snap = ScrapClientSettings.snapToChunks ? MapRenderer.CHUNK_BLOCKS : 1;
        int limit = Math.max(snap, ClientScraps.maxSize() / snap * snap);
        int x = low(anchorX, cornerX, snap, limit);
        int z = low(anchorZ, cornerZ, snap, limit);
        return new ScrapArea(dimension, x, z, high(anchorX, cornerX, snap, limit) - x, high(anchorZ, cornerZ, snap, limit) - z);
    }

    private static int low(int anchor, int corner, int snap, int limit) {
        int anchorCell = Math.floorDiv(anchor, snap) * snap;
        int cornerCell = Math.floorDiv(corner, snap) * snap;
        return cornerCell >= anchorCell ? anchorCell : Math.max(cornerCell, anchorCell + snap - limit);
    }

    private static int high(int anchor, int corner, int snap, int limit) {
        int anchorCell = Math.floorDiv(anchor, snap) * snap;
        int cornerCell = Math.floorDiv(corner, snap) * snap;
        return cornerCell >= anchorCell ? Math.min(cornerCell + snap, anchorCell + limit) : anchorCell + snap;
    }
}
