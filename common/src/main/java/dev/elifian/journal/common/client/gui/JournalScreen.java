package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.JournalSection;
import dev.elifian.journal.common.api.SectionLayout;
import dev.elifian.journal.common.api.TabEdge;
import dev.elifian.journal.common.api.TabShape;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.gui.photo.PhotoViewer;
import dev.elifian.journal.common.client.marker.ClientMarkers;
import dev.elifian.journal.common.client.marker.MarkerEditor;
import dev.elifian.journal.common.client.marker.MarkerTypes;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.module.JournalModule;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.client.input.CharacterEvent;
//$$ import net.minecraft.client.input.KeyEvent;
//$$ import net.minecraft.client.input.MouseButtonEvent;
//#else
import com.mojang.blaze3d.platform.GlConst;
import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.glfw.GLFW;
//#endif

public final class JournalScreen extends Screen {

    private static final Map<ResourceLocation, Integer> SPREADS = new HashMap<>();
    private static @Nullable ResourceLocation lastSection;
    private static final float OPEN_SECONDS = 0.25f;
    private static final float CLOSE_SECONDS = 0.15f;
    private static final Tween.Ease OPEN_EASE = Tween.Ease.backOut(1.4f);
    private static final Tween.Ease CLOSE_EASE = Tween.Ease.backIn(1.6f);
    private static final float OPEN_RISE = 0.12f;
    private static final float MIN_SCALE = 0.01f;
    private static final float TAB_DELAY = 0.08f;
    private static final float TAB_STAGGER = 0.03f;
    private static final float TAB_SECONDS = 0.15f;
    private static final float FOLD_SECONDS = 0.35f;
    private static final int FOLD_SHADOW = 8;
    private static final int FOLD_SHADOW_ALPHA = 0x50;
    private static final int FOLD_SHADOW_INK = 0x1E1008;
    private static final int FAST_TURN = 10;
    private final JournalArt art;
    private final boolean compassAttached;
    private @Nullable CompassWidget compass;
    private List<JournalSection> sections = shownSections();
    private int modules = ClientModules.changes();
    private final List<JournalTab> sectionTabs = new ArrayList<>();
    private final List<JournalTab> markerTabs = new ArrayList<>();
    private List<Marker> markers = List.of();
    private ResourceKey<Level> dimension;
    private JournalLayout layout;
    private JournalSection current;
    private Area previousButton;
    private Area nextButton;
    private int spread;
    private final Tween opening = new Tween();
    private final Tween closing = new Tween();
    private final Tween tabsRising = new Tween();
    private final PageTurn pageTurn = new PageTurn();
    private final Tween folding = new Tween();
    private @Nullable Fold fold;
    private final PhotoViewer photoViewer = new PhotoViewer();
    private final float tabsSeconds;

    private JournalScreen(boolean hasCompass) {
        super(Component.translatable("item.wanderers_journal.journal"));
        JournalSprites.forgetIconBounds();
        art = JournalArt.load(Minecraft.getInstance().getResourceManager());
        compassAttached = hasCompass;
        compass = compassShown() ? new CompassWidget(art) : null;
        current = sections.stream().filter(section -> section.id().equals(lastSection)).findFirst().orElse(sections.getFirst());
        spread = SPREADS.getOrDefault(current.id(), 0);
        tabsSeconds = TAB_SECONDS + TAB_STAGGER * (sections.size() + JournalLayout.LEFT_TAB_TOPS.length);
        opening.start(OPEN_SECONDS);
        tabsRising.startAfter(TAB_DELAY, tabsSeconds);
        JournalSounds.open();
    }

    public static void open(ItemStack journal) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.setScreen(new JournalScreen(JournalItems.hasCompass(journal)));
        OpenJournal.begin(minecraft.player, journal);
    }

    public static void open(ItemStack journal, ResourceLocation section) {
        lastSection = section;
        open(journal);
    }

    public static void forget() {
        SPREADS.clear();
        lastSection = null;
    }

    @Override
    protected void init() {
        pageTurn.invalidate();
        endFold();
        layout = JournalLayout.fit(art, sections);
        JournalGui.setLayout(layout);
        JournalGui.MAP.showCoordinates(compass == null ? null : layout.toScreen(art.compass()));
        previousButton = layout.previousButtonArt();
        nextButton = layout.nextButtonArt();
        sectionTabs.clear();
        int[] slots = new int[TabEdge.values().length];
        for (JournalSection section : sections) {
            int slot = slots[section.tabEdge().ordinal()]++;
            sectionTabs.add(new JournalTab(section.tab(), section.tabEdge(), art, layout, layout.tabAlong(section.tabEdge(), slot), section.icon(), Optional.empty(), section.title(), false,
                    () -> selectTab(section)));
        }
        JournalGui.MARKERS.setCompass(compass != null);
        collectMarkers();
        openCurrent();
    }

    @Override
    public void tick() {
        if (closing.started() && !closing.running()) {
            super.onClose();
            return;
        }
        if (compass != null) compass.tick();
        ResourceKey<Level> here = Minecraft.getInstance().player.level().dimension();
        if (!here.equals(dimension) || !markers.equals(pinned())) collectMarkers();
    }

    @Override
    public void onClose() {
        if (closing.started()) {
            super.onClose();
            return;
        }
        closing.start(CLOSE_SECONDS);
        JournalSounds.close();
    }

    @Override
    public void removed() {
        endFold();
        current.close();
        OpenJournal.end();
        pageTurn.close();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
//#if MC >= 26.4
    //$$ public void extractRenderState(GuiGraphics graphics) {
        //$$ int mouseX = graphics.mouseX();
        //$$ int mouseY = graphics.mouseY();
        //$$ float partialTick = graphics.partialTicks();
//#elseif MC >= 26.1
    //$$ public void extractRenderState(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
//#else
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
//#endif
        if (modules != ClientModules.changes()) showModules();
        if (fold != null && !folding.running()) endFold();
        boolean live = live();
        JournalGui.controls().beginFrame(mouseX, mouseY, interactive());
        renderJournal(graphics, live ? mouseX : JournalControls.NO_POINTER, live ? mouseY : JournalControls.NO_POINTER, partialTick);
        photoViewer.render(graphics, width, height);
    }

    private boolean interactive() {
        return !opening.running() && !closing.started() && !photoViewer.isOpen();
    }

    private boolean live() {
        return interactive() && fold == null;
    }

    private void renderJournal(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
//#if MC < 26.1
        renderBackground(graphics, mouseX, mouseY, partialTick);
//#endif
        boolean settled = !opening.running() && !closing.started();
        graphics.pose().pushPose();
        if (!settled) grow(graphics, closing.started() ? 1.0f - closing.value(CLOSE_EASE) : opening.value(OPEN_EASE));
        boolean markerColumn = current.id().equals(MapSection.ID);
        layout.begin(graphics);
        JournalSprites.blit(graphics, JournalSprites.COVER, art.cover().x(), art.cover().y(), art.cover().width(), art.cover().height(), art.cover().width(), art.cover().height());
        renderTabBodies(graphics, markerColumn);
        renderPaper(graphics);
        if (fold == null && current.layout() == SectionLayout.WIDE) renderSheet(graphics);
        layout.end(graphics);
        JournalTooltip.defer();
        if (fold == null) {
            spread = Math.min(spread, spreads() - 1);
            current.render(graphics, spread * 2, mouseX, mouseY, partialTick);
        } else {
            renderFold(graphics, fold, partialTick);
        }
        layout.begin(graphics);
        renderTabIcons(graphics, markerColumn);
        layout.end(graphics);
        renderTurn(graphics, settled && fold == null);
        if (compass != null && !(CompassWidget.hideOverSections && current.hidesCompass())) compass.render(graphics, layout, partialTick);
        if (fold == null && current.layout() == SectionLayout.SPREAD) {
            layout.begin(graphics);
            renderPageButtons(graphics);
            layout.end(graphics);
        }
        JournalTooltip.drawDeferred(graphics, !pageTurn.turning());
        renderTabTooltip(graphics, mouseX, mouseY, markerColumn);
        MarkerEditor.renderPopup(graphics, mouseX, mouseY, partialTick);
        graphics.pose().popPose();
    }

    private void renderTurn(GuiGraphics graphics, boolean settled) {
        if (!settled || current.layout() != SectionLayout.SPREAD) {
            pageTurn.invalidate();
            return;
        }
        pageTurn.capture(graphics, layout);
        layout.begin(graphics);
        pageTurn.render(graphics, layout);
        layout.end(graphics);
    }

    private void renderSheet(GuiGraphics graphics) {
        JournalSprites.blit(graphics, JournalSprites.MAP_SHEET, art.sheet().x(), art.sheet().y(), art.sheet().width(), art.sheet().height(), art.sheet().width(), art.sheet().height());
    }

    private void renderFold(GuiGraphics graphics, Fold shown, float partialTick) {
        float progress = folding.value(Tween.Ease.QUAD_IN_OUT);
        float covered = shown.opening() ? progress : 1.0f - progress;
        JournalGui.controls().inert(() -> shown.book().render(graphics, shown.opening() ? shown.bookPage() : spread * 2, -1, -1, partialTick));
//#if MC >= 26.1
        //$$ graphics.nextStratum();
//#else
        clearDepth(graphics);
//#endif
        Area sheet = art.sheet();
        int edge = sheet.right() - Math.round(sheet.width() * covered);
        if (edge >= sheet.right()) return;
        layout.begin(graphics);
        JournalGui.scissor(graphics, edge, sheet.y(), sheet.right(), sheet.bottom());
        renderSheet(graphics);
        graphics.disableScissor();
        layout.end(graphics);
        Area visible = layout.toScreen(new Area(edge, sheet.y(), sheet.right() - edge, sheet.height()));
        graphics.enableScissor(visible.x(), visible.y(), visible.right(), visible.bottom());
        JournalGui.controls().inert(() -> shown.sheet().render(graphics, 0, -1, -1, partialTick));
        graphics.disableScissor();
        layout.begin(graphics);
        for (int column = 0; column < FOLD_SHADOW; column++) {
            int strength = FOLD_SHADOW_ALPHA * (FOLD_SHADOW - column) / FOLD_SHADOW;
            graphics.fill(edge - column - 1, sheet.y(), edge - column, sheet.bottom(), strength << 24 | FOLD_SHADOW_INK);
            graphics.fill(edge + column, sheet.y(), edge + column + 1, sheet.bottom(), strength / 2 << 24 | FOLD_SHADOW_INK);
        }
        layout.end(graphics);
    }

    private void renderPaper(GuiGraphics graphics) {
        Area cover = art.cover();
        int left = art.paperLeft() - cover.x();
        int width = art.paperRight() - art.paperLeft();
        PixelArt.blit(graphics, JournalSprites.COVER, art.paperLeft(), cover.y(), width, cover.height(), left, 0.0f, width, cover.height(), cover.width(), cover.height());
    }

    private void renderTabBodies(GuiGraphics graphics, boolean markerColumn) {
        for (int i = 0; i < sectionTabs.size(); i++) {
            sectionTabs.get(i).renderBody(graphics, sections.get(i) == current, tuck(i));
        }
        if (!markerColumn) return;
        for (int i = 0; i < markerTabs.size(); i++) {
            markerTabs.get(i).renderBody(graphics, false, tuck(sectionTabs.size() + i));
        }
    }

    private void renderTabIcons(GuiGraphics graphics, boolean markerColumn) {
        for (int i = 0; i < sectionTabs.size(); i++) {
            JournalTab tab = sectionTabs.get(i);
            tab.track(graphics);
            tab.renderIcon(graphics, sections.get(i) == current, tuck(i));
        }
        if (!markerColumn) return;
        for (int i = 0; i < markerTabs.size(); i++) {
            JournalTab tab = markerTabs.get(i);
            tab.track(graphics);
            tab.renderIcon(graphics, false, tuck(sectionTabs.size() + i));
        }
    }

    private int tuck(int order) {
        float elapsed = tabsRising.progress() * tabsSeconds;
        float rise = Tween.Ease.SINE_OUT.apply(Math.clamp((elapsed - order * TAB_STAGGER) / TAB_SECONDS, 0.0f, 1.0f));
        return Math.round((1.0f - rise) * JournalTab.TUCK);
    }

    private void grow(GuiGraphics graphics, float open) {
        Area book = layout.toScreen(art.cover());
        float centerX = book.x() + book.width() / 2.0f;
        float centerY = book.y() + book.height() / 2.0f;
        float scale = Math.max(open, MIN_SCALE);
        JournalGui.translate(graphics, centerX, centerY + (1.0f - open) * height * OPEN_RISE);
        JournalGui.scale(graphics, scale, scale);
        JournalGui.translate(graphics, -centerX, -centerY);
    }

    private void renderTabTooltip(GuiGraphics graphics, int mouseX, int mouseY, boolean markerColumn) {
        if (MarkerEditor.editing() != null) return;
        for (JournalTab tab : sectionTabs) {
            if (tab.hovered()) {
                JournalTooltip.render(graphics, JournalFonts.font(), tab.title(), mouseX, mouseY);
                return;
            }
        }
        if (!markerColumn) return;
        for (JournalTab tab : markerTabs) {
            if (tab.hovered()) {
                JournalTooltip.render(graphics, JournalFonts.font(), tab.title(), mouseX, mouseY);
                return;
            }
        }
    }

    private void renderPageButtons(GuiGraphics graphics) {
        if (pageTurn.turning() || fold != null) return;
        JournalControls controls = JournalGui.controls();
        if (spread > 0) controls.artButton(graphics, previousButton, () -> turn(-1)).draw(graphics, PageArrow.PREVIOUS);
        if (spread < spreads() - 1) {
            controls.artButton(graphics, nextButton, () -> turn(1)).draw(graphics, PageArrow.NEXT);
        }
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        //$$ double mouseX = event.x();
        //$$ double mouseY = event.y();
        //$$ int button = event.button();
//#else
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
//#endif
        if (photoViewer.mouseClicked(mouseX, mouseY, button)) return true;
        if (!interactive()) return true;
        if (button == InputConstants.MOUSE_BUTTON_LEFT && JournalGui.controls().click(mouseX, mouseY)) return true;
        if (fold != null) return true;
        if (MarkerEditor.mouseClicked(mouseX, mouseY, button)) return true;
        return current.mouseClicked(mouseX, mouseY, button) || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean mouseReleased(MouseButtonEvent event) {
        //$$ double mouseX = event.x();
        //$$ double mouseY = event.y();
        //$$ int button = event.button();
//#else
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
//#endif
        if (photoViewer.mouseReleased()) return true;
        MarkerEditor.mouseReleased();
        return current.mouseReleased(mouseX, mouseY, button) || super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        //$$ double mouseX = event.x();
        //$$ double mouseY = event.y();
        //$$ int button = event.button();
//#else
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
//#endif
        if (photoViewer.mouseDragged(mouseX, mouseY, dragX, dragY)) return true;
        if (MarkerEditor.mouseDragged(mouseX, mouseY, dragX)) return true;
        return current.mouseDragged(mouseX, mouseY, button, dragX, dragY) || super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (photoViewer.mouseScrolled(mouseX, mouseY, scrollY)) return true;
        if (!live()) return true;
        if (MarkerEditor.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
        if (current.mouseScrolled(mouseX, mouseY, scrollX, scrollY)) return true;
        if (current.layout() != SectionLayout.SPREAD) return false;
        turn(scrollY > 0 ? -pageStep() : pageStep());
        return true;
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean keyPressed(KeyEvent event) {
        //$$ int keyCode = event.key();
        //$$ int scanCode = event.scancode();
        //$$ int modifiers = event.modifiers();
//#else
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//#endif
        if (photoViewer.keyPressed(keyCode)) return true;
        if (MarkerEditor.editing() != null && MarkerEditor.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (current.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (MarkerEditor.keyPressed(keyCode, scanCode, modifiers)) return true;
//#if MC >= 26.1
        //$$ if (JournalKeys.OPEN.matches(event) || JournalKeys.MAP.matches(event) || minecraft.options.keyInventory.matches(event)) {
//#else
        if (JournalKeys.OPEN.matches(keyCode, scanCode) || JournalKeys.MAP.matches(keyCode, scanCode) || minecraft.options.keyInventory.matches(keyCode, scanCode)) {
//#endif
            onClose();
            return true;
        }
        int tab = tabNumber(keyCode);
        if (tab >= 0 && (modifiers & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_ALT)) == 0) {
            List<JournalSection> numbered = sections.stream().filter(section -> section.tabEdge() == TabEdge.RIGHT).toList();
            if (tab < numbered.size()) {
                selectTab(numbered.get(tab));
                return true;
            }
        }
        if (current.layout() == SectionLayout.SPREAD) {
            if (keyCode == InputConstants.KEY_LEFT || keyCode == InputConstants.KEY_PAGEUP) {
                turn(-pageStep());
                return true;
            }
            if (keyCode == InputConstants.KEY_RIGHT || keyCode == InputConstants.KEY_PAGEDOWN) {
                turn(pageStep());
                return true;
            }
            if (keyCode == InputConstants.KEY_HOME) {
                turn(-spread);
                return true;
            }
            if (keyCode == InputConstants.KEY_END) {
                turn(spreads() - 1 - spread);
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private static int tabNumber(int keyCode) {
        if (keyCode >= InputConstants.KEY_1 && keyCode <= InputConstants.KEY_9) return keyCode - InputConstants.KEY_1;
        if (keyCode >= InputConstants.KEY_NUMPAD1 && keyCode <= InputConstants.KEY_NUMPAD9) return keyCode - InputConstants.KEY_NUMPAD1;
        return -1;
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean charTyped(CharacterEvent event) {
        //$$ char codePoint = (char) event.codepoint();
        //$$ int modifiers = 0;
//#else
    public boolean charTyped(char codePoint, int modifiers) {
//#endif
        return MarkerEditor.charTyped(codePoint, modifiers) || current.charTyped(codePoint, modifiers) || super.charTyped(codePoint, modifiers);
    }

    private void selectTab(JournalSection section) {
        JournalSounds.tab();
        select(section == current && spread == 0 && section.id().equals(MarkersSection.ID) ? section(MapSection.ID) : section);
    }

    private void focusMarkerTab(Marker marker) {
        JournalSounds.tab();
        if (marker.dim().equals(minecraft.player.level().dimension())) {
            JournalGui.MAP.centerOn(marker.x() + 0.5, marker.z() + 0.5);
        } else {
            focusMarker(marker);
        }
    }

    private void select(JournalSection section) {
        if (section == current) {
            if (spread == 0) return;
            if (current.layout() == SectionLayout.SPREAD) pageTurn.start(-1);
            spread = 0;
            SPREADS.put(current.id(), spread);
            return;
        }
        endFold();
        JournalSection previous = current;
        int previousPage = spread * 2;
        if (current.layout() == SectionLayout.SPREAD && section.layout() == SectionLayout.SPREAD) {
            pageTurn.start(Integer.signum(sections.indexOf(section) - sections.indexOf(current)));
        }
        boolean sheetMoves = current.layout() != section.layout();
        if (!sheetMoves) current.close();
        current = section;
        lastSection = section.id();
        spread = SPREADS.getOrDefault(section.id(), 0);
        openCurrent();
        if (!sheetMoves) return;
        fold = section.layout() == SectionLayout.WIDE ? new Fold(section, previous, previousPage, true) : new Fold(previous, section, 0, false);
        folding.start(FOLD_SECONDS);
    }

    private void endFold() {
        if (fold == null) return;
        (fold.opening() ? fold.book() : fold.sheet()).close();
        fold = null;
        folding.stop();
    }

    private void openCurrent() {
        Area content = layout.content(current.layout());
        current.open(content.x(), content.y(), content.width(), content.height());
        spread = Math.min(Math.max(spread, 0), spreads() - 1);
    }

    private int spreads() {
        return current.layout() == SectionLayout.SPREAD ? (current.pages() + 1) / 2 : 1;
    }

    private static int pageStep() {
        return Screen.hasShiftDown() ? FAST_TURN : 1;
    }

    private void turn(int offset) {
        int target = Math.min(Math.max(spread + offset, 0), spreads() - 1);
        if (target == spread) return;
        int side = Integer.signum(target - spread);
        spread = target;
        SPREADS.put(current.id(), spread);
        pageTurn.start(side);
        JournalGui.controls().press(side < 0 ? previousButton : nextButton);
        JournalSounds.page();
    }

    private void focusMarker(Marker marker) {
        JournalGui.MARKERS.focus(marker.id());
        SPREADS.remove(MarkersSection.ID);
        select(section(MarkersSection.ID));
    }

    public static void firstSpread() {
        if (Minecraft.getInstance().screen instanceof JournalScreen screen) screen.spread = 0;
    }

    public static void showSpread(int target) {
        if (!(Minecraft.getInstance().screen instanceof JournalScreen screen)) return;
        screen.spread = Math.min(Math.max(target, 0), screen.spreads() - 1);
        SPREADS.put(screen.current.id(), screen.spread);
    }

    public static void revealOnMap(Marker marker) {
        if (!(Minecraft.getInstance().screen instanceof JournalScreen screen)) return;
        screen.select(screen.section(MapSection.ID));
        JournalGui.MAP.centerOn(marker.x() + 0.5, marker.z() + 0.5);
    }

    public static void showBiomesOnMap(List<ResourceLocation> biomes, Component subject) {
        if (!(Minecraft.getInstance().screen instanceof JournalScreen screen)) return;
        screen.select(screen.section(MapSection.ID));
        JournalGui.MAP.showBiomes(biomes, subject);
    }

    public static void viewPhoto(ItemStack photo, Area from, float degrees) {
        if (Minecraft.getInstance().screen instanceof JournalScreen screen) {
            screen.photoViewer.open(photo, from, degrees);
        }
    }

    private JournalSection section(ResourceLocation id) {
        return sections.stream().filter(section -> section.id().equals(id)).findFirst().orElseThrow();
    }

    private static List<JournalSection> shownSections() {
        return JournalApi.sections().stream().filter(JournalSection::shown).toList();
    }

    private static List<Marker> pinned() {
        return ClientModules.enabled(JournalModule.MARKERS) ? ClientMarkers.pinned() : List.of();
    }

    private boolean compassShown() {
        return compassAttached && ClientModules.enabled(JournalModule.COMPASS);
    }

    private void showModules() {
        modules = ClientModules.changes();
        List<JournalSection> shown = shownSections();
        boolean compassChanged = compassShown() != (compass != null);
        if (shown.equals(sections) && !compassChanged) return;
        if (compassChanged) compass = compass == null ? new CompassWidget(art) : null;
        sections = shown;
        if (!sections.contains(current)) {
            endFold();
            current.close();
            current = section(MapSection.ID);
            lastSection = current.id();
            spread = 0;
        }
        rebuildWidgets();
    }

    private void collectMarkers() {
        markers = pinned();
        markerTabs.clear();
        dimension = minecraft.player.level().dimension();
        ResourceKey<Level> here = dimension;
        int firstSlot = (int) sections.stream().filter(section -> section.tabEdge() == TabEdge.LEFT).count();
        for (int i = 0; i < markers.size(); i++) {
            Marker marker = markers.get(i);
            Component name = MarkerText.name(marker);
            boolean elsewhere = !marker.dim().equals(here);
            Component title = elsewhere ? WanderersJournal.text("markers.tab_other", name, MarkerText.dimension(marker.dim())) : name;
            markerTabs.add(new JournalTab(TabShape.NOTCH, TabEdge.LEFT, art, layout, layout.tabAlong(TabEdge.LEFT, firstSlot + i), MarkerTypes.get(marker.type()).icon(), marker.color(), title, elsewhere,
                    () -> focusMarkerTab(marker)));
        }
    }

    private record Fold(JournalSection sheet, JournalSection book, int bookPage, boolean opening) {
    }

//#if MC < 26.1
    private static void clearDepth(GuiGraphics graphics) {
        graphics.flush();
        RenderSystem.clear(GlConst.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }
//#endif
}
