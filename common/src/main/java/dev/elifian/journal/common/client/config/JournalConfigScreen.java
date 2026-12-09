package dev.elifian.journal.common.client.config;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.ButtonStyle;
import dev.elifian.journal.common.client.gui.JournalButton;
import dev.elifian.journal.common.client.gui.JournalControls;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalIcon;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.JournalTab;
import dev.elifian.journal.common.client.gui.JournalTooltip;
import dev.elifian.journal.common.client.gui.NineSlice;
import dev.elifian.journal.common.client.gui.SearchField;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import net.minecraft.client.input.CharacterEvent;
//$$ import net.minecraft.client.input.KeyEvent;
//$$ import net.minecraft.client.input.MouseButtonEvent;
//#endif

public final class JournalConfigScreen extends Screen {

    private static final NineSlice PANEL = NineSlice.art("config/panel", 32, 12, NineSlice.Fill.STRETCH);
    private static final NineSlice TAB = NineSlice.art("config/tab", 40, 14, NineSlice.Fill.STRETCH);
    private static final int PANEL_WIDTH = 344;
    private static final int MAX_HEIGHT = 400;
    private static final int MARGIN = 6;
    private static final int PADDING = 4;
    private static final int TAB_RISE = 13;
    private static final int TAB_SPACE = TAB_RISE + JournalTab.ACTIVE_PULL;
    private static final int TAB_INSET = 10;
    private static final int DONE_PADDING = 10;
    private static final int TAB_PADDING = 8;
    private static final int TAB_GAP = 1;
    private static final int SEARCH_GAP = 4;
    private static final int LIST_GAP = 6;

    private final @Nullable Screen parent;
    private final JournalControls controls = new JournalControls();
    private final SearchField search;
    private final ConfigList list;
    private ConfigTab tab = ConfigTab.CLIENT;
    private @Nullable Component unavailable;

    public JournalConfigScreen(@Nullable Screen parent) {
        super(Component.translatable("config.wanderers_journal.title"));
        this.parent = parent;
        controls.setStyle(ButtonStyle.STILL);
        this.search = new SearchField(Component.translatable("config.wanderers_journal.search"), controls, this::fill);
        this.list = new ConfigList(controls);
        fill();
    }

    @Override
    public void tick() {
        if (!Objects.equals(tab.unavailable(), unavailable)) fill();
        else list.refresh();
    }

    @Override
//#if MC >= 26.4
    //$$ public void extractBackground(GuiGraphics graphics) {
//#elseif MC >= 26.1
    //$$ public void extractBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
//#else
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
//#endif
//#if MC >= 26.4
        //$$ if (minecraft.level == null) renderPanorama(graphics);
//#else
        if (minecraft.level == null) renderPanorama(graphics, partialTick);
//#endif
        renderTransparentBackground(graphics);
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
        Font font = JournalFonts.font();
//#if MC < 26.1
        renderBackground(graphics, mouseX, mouseY, partialTick);
//#endif
        controls.beginFrame(mouseX, mouseY, true);
        int panelWidth = Math.min(PANEL_WIDTH, width - 2 * MARGIN);
        int panelHeight = Math.min(MAX_HEIGHT, height - TAB_SPACE - 2 * MARGIN);
        Area panel = new Area((width - panelWidth) / 2, (height - panelHeight + TAB_SPACE) / 2, panelWidth, panelHeight);
        renderTabs(graphics, panel);
        PANEL.draw(graphics, panel);
        int inset = PANEL.borderWidth() + PADDING;
        Area content = new Area(panel.x() + inset, panel.y() + inset, panel.width() - 2 * inset, panel.height() - 2 * inset);
        graphics.drawString(font, title, content.x(), content.y() + (JournalIcon.SIZE - font.lineHeight) / 2 + 1, JournalPalette.INK, false);
        int searchTop = content.y() + JournalIcon.SIZE + SEARCH_GAP;
        search.render(graphics, new Area(content.x(), searchTop, content.width(), SearchField.HEIGHT), mouseX, mouseY, partialTick);
        int listTop = searchTop + SearchField.HEIGHT + LIST_GAP;
        int doneWidth = font.width(CommonComponents.GUI_DONE) + 2 * DONE_PADDING;
        Area done = new Area(content.x() + (content.width() - doneWidth) / 2, content.bottom() - SearchField.HEIGHT, doneWidth, SearchField.HEIGHT);
        List<Component> tooltip = list.render(graphics, new Area(content.x(), listTop, content.width(), done.y() - LIST_GAP - listTop), mouseX, mouseY, partialTick);
        controls.artButton(graphics, done, this::onClose).draw(graphics, this::renderDone);
        if (tooltip != null) JournalTooltip.render(graphics, font, tooltip, mouseX, mouseY);
    }

    private void renderTabs(GuiGraphics graphics, Area panel) {
        Font font = JournalFonts.font();
        int x = panel.x() + TAB_INSET;
        for (ConfigTab each : ConfigTab.values()) {
            Component name = each.title();
            int tabWidth = font.width(name) + 2 * TAB_PADDING;
            boolean active = each == tab;
            JournalButton button = controls.artButton(graphics, new Area(x, panel.y() - TAB_SPACE, tabWidth, TAB_SPACE),
                    () -> select(each));
            boolean hovered = button.hovered();
            int top = panel.y() - TAB_RISE - (active ? JournalTab.ACTIVE_PULL : 0);
            JournalSprites.shade(graphics, JournalTab.shade(active, hovered));
            TAB.draw(graphics, x, top, tabWidth, panel.y() - top + PANEL.borderWidth());
            JournalSprites.unshade(graphics);
            int labelX = x + TAB_PADDING;
            int labelY = top + (TAB_RISE - font.lineHeight) / 2 + 1;
//#if MC >= 26.1
            //$$ button.at(new Area(x, top, tabWidth, TAB_RISE)).draw(graphics, (labelGraphics, popped) -> labelGraphics.text(font, name, labelX, labelY, JournalPalette.INK, false));
//#else
            button.at(new Area(x, top, tabWidth, TAB_RISE)).draw(graphics, (labelGraphics, popped) -> labelGraphics.drawString(font, name, labelX, labelY, JournalPalette.INK, false));
//#endif
            x += tabWidth + TAB_GAP;
        }
    }

    private void renderDone(GuiGraphics graphics, JournalButton button) {
        Font font = JournalFonts.font();
        Area done = button.area();
        ButtonStyle.HOVER_FRAME.draw(graphics, done);
        graphics.drawString(font, CommonComponents.GUI_DONE, done.x() + DONE_PADDING, done.y() + (done.height() - font.lineHeight) / 2 + 1, JournalPalette.INK, false);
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
        if (button != InputConstants.MOUSE_BUTTON_LEFT) return false;
        controls.click(mouseX, mouseY);
        search.mouseClicked(mouseX, mouseY, button);
        list.mouseClicked(mouseX, mouseY);
        return true;
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        //$$ double mouseX = event.x();
        //$$ double mouseY = event.y();
//#else
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
//#endif
        list.mouseDragged(mouseX, mouseY);
        return true;
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean mouseReleased(MouseButtonEvent event) {
//#else
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
//#endif
        list.mouseReleased();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        list.mouseScrolled(scrollY);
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
        return search.keyPressed(keyCode, scanCode, modifiers) || list.keyPressed(keyCode, scanCode, modifiers) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
//#if MC >= 26.1
    //$$ public boolean charTyped(CharacterEvent event) {
        //$$ char codePoint = (char) event.codepoint();
        //$$ int modifiers = 0;
//#else
    public boolean charTyped(char codePoint, int modifiers) {
//#endif
        return search.charTyped(codePoint, modifiers) || list.charTyped(codePoint, modifiers);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    private void select(ConfigTab selected) {
        if (selected == tab) return;
        JournalSounds.tab();
        tab = selected;
        fill();
    }

    private void fill() {
        unavailable = tab.unavailable();
        list.show(tab, search.value());
    }
}
