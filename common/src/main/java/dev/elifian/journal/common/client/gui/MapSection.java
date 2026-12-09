package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.JournalSection;
import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.SectionLayout;
import dev.elifian.journal.common.api.TabShape;
import dev.elifian.journal.common.api.WorldWrap;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.bestiary.BestiaryArt;
import dev.elifian.journal.common.client.hotkey.Hotkeys;
import dev.elifian.journal.common.client.map.BiomeHighlight;
import dev.elifian.journal.common.client.map.ClientMapCache;
import dev.elifian.journal.common.client.map.MapExport;
import dev.elifian.journal.common.client.map.MapRenderer;
import dev.elifian.journal.common.client.map.MapSearch;
import dev.elifian.journal.common.client.map.MapSettings;
import dev.elifian.journal.common.client.map.MapView;
import dev.elifian.journal.common.client.marker.MarkerEditor;
import dev.elifian.journal.common.module.JournalModule;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalLong;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import com.mojang.blaze3d.platform.InputConstants;
//#else
import org.lwjgl.glfw.GLFW;
//#endif

public final class MapSection implements JournalSection {

    public static final ResourceLocation ID = WanderersJournal.id("map");

    private static final float BUTTON_IDLE_SHADE = 0.8f;
    private static final int LABEL_MARGIN = 4;
    private static final int PERCENT = 100;

    private final Map<ResourceKey<Level>, MapView> views = new HashMap<>();
    private final List<MapTool> tools = new ArrayList<>();
    private final List<ButtonLayout> toolButtons = new ArrayList<>();
    private final Component title = WanderersJournal.text("section.map");
    private final Component centerLabel = WanderersJournal.text("map.center");
    private final Component followingLabel = WanderersJournal.text("map.following");
    private final Component hideBiomesLabel = WanderersJournal.text("map.biomes.hide");
    private final Component exportLabel = WanderersJournal.text("map.export");
    private final MapSearchBar search = new MapSearchBar(this::jump, icon(JournalSprites.MAP_SEARCH));
    private @Nullable MapView view;
    private @Nullable Area compass;
    private Area area = Area.EMPTY;
    private Area toolbarArt = Area.EMPTY;
    private ButtonLayout toolbar;
    private Area biomesLabel = Area.EMPTY;
    private boolean dragging;
    private boolean following;
    private @Nullable ResourceLocation shownBiome;

    public MapSection() {
        addButton(ButtonLayout.button(JournalSprites.ICON_SIZE, icon(JournalSprites.CENTER), () -> following ? followingLabel : centerLabel, this::follow).hotkey(Hotkeys.CENTER).selectedWhen(() -> following));
        addButton(ButtonLayout.button(JournalSprites.ICON_SIZE, icon(JournalSprites.MAP_EXPORT), this::exportTooltip, this::export).shownWhen(() -> ClientModules.enabled(JournalModule.EXPORT)).enabledWhen(() -> !MapExport.running()));
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public Component title() {
        return title;
    }

    @Override
    public TabShape tab() {
        return TabShape.ROUND;
    }

    @Override
    public ResourceLocation icon() {
        return JournalSprites.tabIcon("map");
    }

    @Override
    public SectionLayout layout() {
        return SectionLayout.WIDE;
    }

    public void addTool(MapTool tool) {
        tools.add(tool);
        ButtonLayout.Button button = ButtonLayout.button(JournalSprites.ICON_SIZE, icon(tool.icon()), tool::label, () -> toggle(tool))
                .hotkey(tool.hotkey())
                .shownWhen(tool::available)
                .selectedWhen(tool::active);
        addButton(button);
    }

    private void addButton(ButtonLayout button) {
        toolButtons.add(button);
        toolbar = ButtonLayout.row(ButtonLayout.Direction.LEFT, ButtonStyle.MAP_TOOL_GAP, toolButtons.toArray(ButtonLayout[]::new));
    }

    public void showCoordinates(@Nullable Area compassArea) {
        compass = compassArea;
    }

    public void centerOn(double worldX, double worldZ) {
        following = false;
        if (view != null) view.centerOn(worldX, worldZ);
    }

    public void showBiomes(List<ResourceLocation> biomes, Component subject) {
        if (view != null) BiomeHighlight.show(view.dimension(), biomes, subject);
    }

    public void reset() {
        views.clear();
        view = null;
        for (MapTool tool : tools) tool.stop();
        search.clear();
    }

    @Override
    public void open(int left, int top, int width, int height) {
        LocalPlayer player = Minecraft.getInstance().player;
        ResourceKey<Level> dimension = player.level().dimension();
        view = views.computeIfAbsent(dimension, key -> newView(key, player));
        view.setArea(left, top, width, height);
        area = new Area(left, top, width, height);
        Area content = JournalGui.layout().contentArt(SectionLayout.WIDE);
        int margin = ButtonStyle.MAP_TOOL_MARGIN;
        toolbarArt = new Area(content.x() + margin, content.y() + margin, content.width() - 2 * margin, content.height() - 2 * margin);
        dragging = false;
        if (following) centerOnPlayer(view, player);
    }

    @Override
    public void close() {
        dragging = false;
        for (MapTool tool : tools) tool.close();
        BiomeHighlight.clear();
    }

    @Override
    public void render(GuiGraphics graphics, int page, int mouseX, int mouseY, float partialTick) {
        if (following) follow(partialTick);
        view.tick();
        for (MapTool tool : tools) {
            if (tool.active() && !tool.available()) tool.stop();
        }
        if (!ClientModules.enabled(JournalModule.BESTIARY)) BiomeHighlight.clear();
        boolean overMap = JournalGui.controls().region(graphics, area);
        int pointerX = overMap ? mouseX : JournalControls.NO_POINTER;
        int pointerY = overMap ? mouseY : JournalControls.NO_POINTER;
        MapRenderer.render(graphics, view, pointerX, pointerY, partialTick);
        for (MapTool tool : tools) tool.renderOnMap(graphics, view);
        boolean overLabel = renderBiomes(graphics);
        JournalLayout layout = JournalGui.layout();
        layout.begin(graphics);
        Component buttonTooltip = toolbar.render(graphics, toolbarArt, ButtonLayout.Anchor.TOP_RIGHT);
        Component panelTooltip = null;
        int artMouseX = (int) Math.floor(layout.artX(mouseX));
        int artMouseY = (int) Math.floor(layout.artY(mouseY));
        List<Component> searchTooltip = search.render(graphics, toolbarArt.x(), toolbarArt.y(), artMouseX, artMouseY, partialTick);
        for (MapTool tool : tools) {
            Component panel = tool.renderPanel(graphics, view, artMouseX, artMouseY, partialTick);
            if (panel != null) panelTooltip = panel;
        }
        layout.end(graphics);
        List<Component> tooltip = searchTooltip.isEmpty() ? tooltip(pointerX, pointerY, buttonTooltip != null ? buttonTooltip : panelTooltip, overLabel, overMap) : searchTooltip;
        if (!tooltip.isEmpty()) JournalTooltip.render(graphics, JournalFonts.font(), tooltip, mouseX, mouseY);
    }

    private static JournalButton.Art icon(ResourceLocation icon) {
        return (graphics, button) -> drawIcon(graphics, button, icon);
    }

    private static void drawIcon(GuiGraphics graphics, JournalButton button, ResourceLocation icon) {
        Area art = button.area();
        int size = JournalSprites.ICON_SIZE;
        JournalSprites.shade(graphics, button.hovered() || button.selected() ? 1.0f : BUTTON_IDLE_SHADE);
        if (button.selected()) {
            JournalSprites.art(graphics, JournalSprites.CENTER_ACTIVE, art.x() - 1, art.y() - 1, size + 2, size + 2, 0, 0, size + 2, size + 2);
        }
        JournalSprites.art(graphics, icon, art.x(), art.y(), size, size, 0, 0, size, size);
        JournalSprites.unshade(graphics);
    }

    private void toggle(MapTool tool) {
        if (!tool.active()) {
            for (MapTool other : tools) {
                if (other.active()) other.stop();
            }
        }
        tool.toggle();
    }

    private boolean toolActive() {
        for (MapTool tool : tools) {
            if (tool.active()) return true;
        }
        return false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!area.contains(mouseX, mouseY)) return false;
        if (search.mouseClicked(JournalGui.layout().artX(mouseX), JournalGui.layout().artY(mouseY), button)) {
            return true;
        }
        for (MapTool tool : tools) {
            if (tool.mouseClicked(view, mouseX, mouseY, button)) return true;
        }
        if (!toolActive() && MapRenderer.mouseClicked(view, mouseX, mouseY, button)) return true;
        dragging = true;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean handled = dragging;
        dragging = false;
        for (MapTool tool : tools) handled |= tool.mouseReleased(button);
        return handled;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        for (MapTool tool : tools) {
            if (tool.mouseDragged(view, mouseX, mouseY)) return true;
        }
        if (!dragging) return false;
        following = false;
        view.pan(dragX, dragY);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!area.contains(mouseX, mouseY)) return false;
        for (MapTool tool : tools) {
            if (tool.mouseScrolled(mouseX, mouseY)) return true;
        }
        view.zoom(scrollY, following ? area.x() + area.width() / 2.0 : mouseX, following ? area.y() + area.height() / 2.0 : mouseY);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (search.keyPressed(keyCode, scanCode, modifiers)) return true;
        for (MapTool tool : tools) {
            if (tool.keyPressed(keyCode, scanCode, modifiers)) return true;
        }
        if (JournalGui.controls().typing() || (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) != 0) {
            return false;
        }
        for (MapTool tool : tools) {
            if (tool.available() && tool.hotkey().matches(keyCode)) {
                toggle(tool);
                return true;
            }
        }
        return mapKey(keyCode);
    }

    private boolean mapKey(int keyCode) {
        double centerX = area.x() + area.width() / 2.0;
        double centerY = area.y() + area.height() / 2.0;
        int step = MapSettings.panStep;
        if (Hotkeys.CENTER.matches(keyCode)) follow();
        else if (Hotkeys.ZOOM_IN.matches(keyCode)) view.zoom(1.0, centerX, centerY);
        else if (Hotkeys.ZOOM_OUT.matches(keyCode)) view.zoom(-1.0, centerX, centerY);
        else if (Hotkeys.BIOMES.matches(keyCode) && BiomeHighlight.status() != null) hideBiomes();
        else if (Hotkeys.SEARCH.matches(keyCode) && MapSearch.available()) search.focus();
        else if (following) return false;
        else if (Hotkeys.PAN_UP.matches(keyCode)) view.pan(0.0, step);
        else if (Hotkeys.PAN_DOWN.matches(keyCode)) view.pan(0.0, -step);
        else if (Hotkeys.PAN_LEFT.matches(keyCode)) view.pan(step, 0.0);
        else if (Hotkeys.PAN_RIGHT.matches(keyCode)) view.pan(-step, 0.0);
        else return false;
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (search.charTyped(codePoint, modifiers)) return true;
        for (MapTool tool : tools) {
            if (tool.charTyped(codePoint, modifiers)) return true;
        }
        return false;
    }

    private static MapView newView(ResourceKey<Level> dimension, LocalPlayer player) {
        MapView created = new MapView(dimension, MapKind.JOURNAL);
        centerOnPlayer(created, player);
        return created;
    }

    private void follow() {
        JournalSounds.click();
        if (following) following = false;
        else startFollowing();
    }

    private void startFollowing() {
        LocalPlayer player = Minecraft.getInstance().player;
        ResourceKey<Level> dimension = player.level().dimension();
        if (!dimension.equals(view.dimension())) {
            view = views.computeIfAbsent(dimension, key -> newView(key, player));
            view.setArea(area.x(), area.y(), area.width(), area.height());
        }
        following = true;
        follow(1.0f);
    }

    private void follow(float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        WorldWrap wrap = JournalApi.worldWrap();
        ResourceKey<Level> dimension = player.level().dimension();
        double x = wrap.nearestX(dimension, wrap.wrapX(dimension, Mth.lerp(partialTick, player.xo, player.getX())), view.centerX());
        double z = wrap.nearestZ(dimension, wrap.wrapZ(dimension, Mth.lerp(partialTick, player.zo, player.getZ())), view.centerZ());
        if (view.gliding() || Math.hypot(x - view.centerX(), z - view.centerZ()) * view.scale() > 1.0) {
            view.glideTo(x, z);
        } else {
            view.centerOn(x, z);
        }
    }

    private static void centerOnPlayer(MapView mapView, LocalPlayer player) {
        WorldWrap wrap = JournalApi.worldWrap();
        ResourceKey<Level> dimension = player.level().dimension();
        mapView.centerOn(wrap.wrapX(dimension, player.getX()), wrap.wrapZ(dimension, player.getZ()));
    }

    private boolean renderBiomes(GuiGraphics graphics) {
        OptionalLong focus = BiomeHighlight.takeFocus(view.dimension(), view.centerX(), view.centerZ());
        if (focus.isPresent()) {
            ChunkPos chunk = new ChunkPos(focus.getAsLong());
            double x = chunk.getMiddleBlockX();
            double z = chunk.getMiddleBlockZ();
            if (!area.contains(view.screenXNearest(x), view.screenYNearest(z))) {
                following = false;
                view.glideTo(x, z);
            }
        }
        Component status = BiomeHighlight.status();
        if (status == null) {
            biomesLabel = Area.EMPTY;
            return false;
        }
        boolean hovered = JournalGui.controls().button(graphics, biomesLabel, this::hideBiomes);
        Area bar = search.area();
        int labelTop = bar.equals(Area.EMPTY) ? area.y() + LABEL_MARGIN : JournalGui.layout().toScreen(bar).bottom() + LABEL_MARGIN;
        biomesLabel = JournalTooltip.label(graphics, JournalFonts.font(), status, area.x() + LABEL_MARGIN, labelTop, hovered);
        return hovered;
    }

    private void hideBiomes() {
        JournalSounds.click();
        BiomeHighlight.clear();
        biomesLabel = Area.EMPTY;
    }

    private void jump(int direction) {
        LocalPlayer player = Minecraft.getInstance().player;
        WorldWrap wrap = JournalApi.worldWrap();
        ResourceKey<Level> dimension = view.dimension();
        OptionalLong place = MapSearch.next(wrap.wrapX(dimension, player.getX()), wrap.wrapZ(dimension, player.getZ()), direction);
        if (place.isEmpty()) return;
        JournalSounds.click();
        ChunkPos chunk = new ChunkPos(place.getAsLong());
        following = false;
        view.glideTo(wrap.nearestX(dimension, chunk.getMiddleBlockX(), view.centerX()), wrap.nearestZ(dimension, chunk.getMiddleBlockZ(), view.centerZ()));
    }

    private Component exportTooltip() {
        return MapExport.running() ? WanderersJournal.text("map.export.progress", Mth.floor(MapExport.progress() * PERCENT)) : exportLabel;
    }

    private void export() {
        JournalSounds.click();
        MapExport.start(view.dimension());
    }

    private List<Component> tooltip(int mouseX, int mouseY, @Nullable Component toolbarTooltip, boolean overLabel, boolean overMap) {
        if (MarkerEditor.editing() != null) return List.of();
        if (toolbarTooltip != null) return List.of(toolbarTooltip);
        if (overLabel) return List.of(Hotkeys.BIOMES.hint(hideBiomesLabel));
        if (!overMap) return List.of();
        for (MapTool tool : tools) {
            Component toolTooltip = tool.tooltip(view, mouseX, mouseY);
            if (toolTooltip != null) return List.of(toolTooltip);
        }
        List<Component> overlay = MapRenderer.tooltip(view, mouseX, mouseY);
        if (!overlay.isEmpty()) return overlay;
        if (compass == null || dragging || compass.contains(mouseX, mouseY)) return List.of();
        WorldWrap wrap = JournalApi.worldWrap();
        return coordinates(Mth.floor(wrap.wrapX(view.dimension(), view.worldX(mouseX))), Mth.floor(wrap.wrapZ(view.dimension(), view.worldZ(mouseY))));
    }

    private List<Component> coordinates(int worldX, int worldZ) {
        List<Component> lines = new ArrayList<>(2);
        ResourceLocation biome = ClientMapCache.biomeAt(view.dimension(), worldX, worldZ);
        if (biome != null) shownBiome = biome;
        else if (!ClientMapCache.hasTile(view.dimension(), worldX, worldZ)) shownBiome = null;
        if (shownBiome != null) lines.add(BestiaryArt.biome(shownBiome));
        lines.add(WanderersJournal.text("coordinates", worldX, worldZ));
        return lines;
    }
}
