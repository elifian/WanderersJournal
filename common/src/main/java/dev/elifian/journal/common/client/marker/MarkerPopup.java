package dev.elifian.journal.common.client.marker;

import com.mojang.blaze3d.platform.InputConstants;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalPalette;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ServerJournal;
import dev.elifian.journal.common.client.gui.Area;
import dev.elifian.journal.common.client.gui.ButtonLayout;
import dev.elifian.journal.common.client.gui.ButtonStyle;
import dev.elifian.journal.common.client.gui.ColourPicker;
import dev.elifian.journal.common.client.gui.JournalButton;
import dev.elifian.journal.common.client.gui.JournalControls;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalIcon;
import dev.elifian.journal.common.client.gui.JournalSounds;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.MarkerText;
import dev.elifian.journal.common.client.gui.TextArea;
import dev.elifian.journal.common.client.marker.MarkerTypes.MarkerType;
import dev.elifian.journal.common.client.stroke.Pen;
import dev.elifian.journal.common.item.JournalItems;
import dev.elifian.journal.common.item.ink.JournalInk;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.marker.MarkerRules;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.platform.Services;
import java.util.List;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.gui.WidgetClicks;
//$$ import net.minecraft.client.input.CharacterEvent;
//#endif

final class MarkerPopup {

    private static final int SLOT = 18;
    private static final int VISIBLE = 6;
    private static final int ARROW = 9;
    private static final int INNER_WIDTH = 2 * ARROW + VISIBLE * SLOT;
    private static final int FIELD_HEIGHT = 12;
    private static final int NAME_ROW = FIELD_HEIGHT + 3;
    private static final int BUTTON = JournalIcon.SIZE;
    private static final int LABEL_GAP = 4;
    private static final int ROW_GAP = 3;
    private static final int GAP = 4;
    private static final int COLOUR_WIDTH = INNER_WIDTH - 2 * (BUTTON + GAP);
    private static final int PALETTE_HEIGHT = 28;
    private static final int PALETTE_ROWS = PALETTE_HEIGHT + ROW_GAP + ColourPicker.FIELD_HEIGHT;
    private static final int HEX_WIDTH = 46;
    private static final int NOTE_LINES = 3;
    private static final int PADDING = MarkerArt.border() + 2;
    private static final int POINTER_GAP = 10;
    private static final int SCREEN_MARGIN = 2;
    private static final int LETTER_HEIGHT = 8;
    private static final int PREVIEW_PADDING = 2;
    private static final double DRAG_STEP = 8.0;
    private static final String[] SIZE_NAMES = {"small", "medium", "large"};

    private final Marker draft;
    private final boolean existing;
    private final boolean editable;
    private final Font font = JournalFonts.font();
    private final EditBox field;
    private final TextArea notes;
    private final ColourPicker colours;
    private final List<MarkerType> types = MarkerTypes.all();
    private final Component hint = Component.translatable("marker.wanderers_journal.popup.hint");
    private final Component spacedLabel = Component.translatable("marker.wanderers_journal.popup.spaced");
    private final ButtonLayout closeActions;
    private ResourceLocation type;
    private Visibility visibility;
    private Optional<Integer> color;
    private boolean pinned;
    private int scroll;
    private boolean closed;
    private boolean palette;
    private int lastPick = -1;
    private long lastPickTime;
    private int left;
    private int top;
    private int width;
    private int height;
    private int ribbonLeft;
    private int ribbonTop;
    private Area colourRow = Area.EMPTY;
    private Area notesRow = Area.EMPTY;
    private Area actions = Area.EMPTY;
    private Area sizeButton = Area.EMPTY;
    private Area preview = Area.EMPTY;
    private Area spacingRow = Area.EMPTY;
    private int size;
    private int angle;
    private boolean spaced;
    private boolean turning;
    private double turnDrag;

    MarkerPopup(Marker draft, boolean existing) {
        this.draft = draft;
        this.existing = existing;
        this.editable = !existing || ClientMarkers.editable(draft);
        this.type = draft.type();
        this.visibility = draft.visibility();
        this.color = draft.color();
        this.pinned = ClientMarkers.isPinned(draft.id());
        this.size = draft.size();
        this.angle = draft.angle();
        this.spaced = draft.spaced();
        this.field = new EditBox(font, 0, 0, INNER_WIDTH, FIELD_HEIGHT, hint);
        field.setBordered(false);
        field.setMaxLength(Marker.MAX_LABEL);
        field.setTextColor(JournalPalette.INK);
        field.setTextColorUneditable(JournalPalette.INK);
        Services.PLATFORM.setTextShadow(field, false);
        field.setValue(draft.shownLabel());
        field.setEditable(editable);
        field.setFocused(editable);
        notes = new TextArea(INNER_WIDTH, NOTE_LINES, Marker.MAX_DESCRIPTION, Component.translatable("marker.wanderers_journal.popup.description"));
        notes.setValue(draft.description());
        colours = new ColourPicker(HEX_WIDTH, this::recolour);
        scroll = Math.clamp(selectedIndex() - VISIBLE / 2, 0, maxScroll());
        ButtonLayout.Button delete = ButtonLayout.button(BUTTON, JournalIcon.DELETE.framed(), () -> Component.translatable("marker.wanderers_journal.popup.delete"), this::delete).shownWhen(() -> existing && editable);
        ButtonLayout.Button confirm = ButtonLayout.button(BUTTON, JournalIcon.CONFIRM.framed(), this::confirmText, this::confirm).shownWhen(() -> editable);
        ButtonLayout.Button cancel = ButtonLayout.button(BUTTON, JournalIcon.CANCEL.framed(), this::cancelText, this::cancel);
        closeActions = ButtonLayout.row(ButtonLayout.Direction.LEFT, ROW_GAP, confirm, cancel, delete);
    }

    boolean closed() {
        return closed;
    }

    Marker current() {
        String label = field.getValue().trim();
        return draft.with(type, label.equals(draft.shownLabel()) ? draft.label() : label, visibility, size, angle, spaced, color, notes.value());
    }

    @Nullable Component render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, Anchor anchor, Area screen) {
        layout(anchor, screen);
        JournalControls controls = JournalGui.controls();
        controls.modal();
        return controls.styled(ButtonStyle.STILL, () -> renderPanel(graphics, mouseX, mouseY, partialTick, anchor));
    }

    private @Nullable Component renderPanel(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, Anchor anchor) {
        JournalGui.controls().region(graphics, new Area(left, top, width, height));
        MarkerArt.panel(graphics, left, top, width, height);
        if (anchor instanceof Anchor.Point(int x, int y)) {
            MarkerArt.pointer(graphics, left, top, width, height, Math.clamp(x, left + PADDING, left + width - PADDING), top > y);
        }
        MarkerArt.underline(graphics, field.getX() - 2, field.getY() + FIELD_HEIGHT + 1, INNER_WIDTH + 4, false);
        if (field.getValue().isEmpty()) {
            graphics.drawString(font, hint, field.getX(), field.getY() + 2, JournalPalette.INK_FADED, false);
        }
//#if MC >= 26.4
        //$$ field.extractRenderState(graphics);
//#else
        field.render(graphics, mouseX, mouseY, partialTick);
//#endif
        Component tooltip = renderRibbon(graphics);
        if (lettering()) tooltip = latest(tooltip, renderLettering(graphics));
        if (editable) tooltip = latest(tooltip, renderColours(graphics, mouseX, mouseY, partialTick));
        if (notesRow != Area.EMPTY) notes.render(graphics, notesRow.x(), notesRow.y());
        return latest(tooltip, renderActions(graphics));
    }

    void mouseClicked(double mouseX, double mouseY, int button) {
        if (!inside(mouseX, mouseY)) {
            closed = true;
            return;
        }
        turning = button == InputConstants.MOUSE_BUTTON_LEFT && editable && lettering() && preview.contains(mouseX, mouseY);
        turnDrag = 0.0;
        if (button != InputConstants.MOUSE_BUTTON_LEFT || !editable) return;
        if (mouseY >= field.getY() - 2 && mouseY < field.getY() + FIELD_HEIGHT + 3) {
            focus(Input.NAME);
//#if MC >= 26.1
            //$$ field.mouseClicked(WidgetClicks.at(mouseX, mouseY, button), false);
//#else
            field.mouseClicked(mouseX, mouseY, button);
//#endif
        } else if (notes.mouseClicked(mouseX, mouseY)) focus(Input.NOTES);
        else if (colours.mouseClicked(mouseX, mouseY) && colours.field().isFocused()) focus(Input.HEX);
    }

    boolean mouseDragged(double mouseX, double mouseY, double dragX) {
        if (colours.mouseDragged(mouseX, mouseY) || notes.mouseDragged(mouseX, mouseY)) return true;
        if (!turning) return false;
        turnDrag += dragX;
        int steps = (int) (turnDrag / DRAG_STEP);
        if (steps != 0) {
            turnDrag -= steps * DRAG_STEP;
            turn(steps);
        }
        return true;
    }

    void mouseReleased() {
        turning = false;
        colours.mouseReleased();
        notes.mouseReleased();
    }

    boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!inside(mouseX, mouseY)) return false;
        int steps = (int) Math.signum(scrollY != 0.0 ? -scrollY : scrollX);
        if (editable && lettering() && steps != 0 && preview.contains(mouseX, mouseY)) turn(steps);
        else if (steps != 0 && overRibbon(mouseX, mouseY)) scrollRibbon(steps);
        else if (notes.contains(mouseX, mouseY)) notes.scroll(steps);
        return true;
    }

    void keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE) closed = true;
        else if (!editable) return;
        else if (notes.focused()) notes.keyPressed(keyCode, scanCode, modifiers);
        else if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) confirm();
        else if (colours.field().isFocused()) colours.field().keyPressed(keyCode, scanCode, modifiers);
        else field.keyPressed(keyCode, scanCode, modifiers);
    }

    void charTyped(char codePoint, int modifiers) {
        if (!editable) return;
        if (notes.focused()) notes.charTyped(codePoint);
        else if (colours.field().isFocused()) colours.field().charTyped(codePoint, modifiers);
        else field.charTyped(codePoint, modifiers);
    }

    private void focus(Input input) {
        field.setFocused(input == Input.NAME);
        notes.setFocused(input == Input.NOTES);
        colours.field().setFocused(input == Input.HEX);
    }

    private void layout(Anchor anchor, Area screen) {
        int ribbonOffset = PADDING + NAME_ROW + GAP;
        int letteringOffset = ribbonOffset + SLOT + GAP;
        int y = lettering() ? letteringOffset + SLOT + GAP : letteringOffset;
        int colourOffset = y;
        int colourHeight = palette ? PALETTE_ROWS : BUTTON;
        if (editable) y += colourHeight + GAP;
        int notesOffset = y;
        boolean noted = editable || !draft.description().isEmpty();
        if (noted) y += notes.height() + GAP;
        width = INNER_WIDTH + 2 * PADDING;
        height = y + BUTTON + PADDING;
        switch (anchor) {
            case Anchor.Point(int x, int pointY) -> {
                int tallest = editable ? height - colourHeight + PALETTE_ROWS : height;
                boolean below = pointY + POINTER_GAP + tallest + SCREEN_MARGIN <= screen.bottom();
                place(x - width / 2, below ? pointY + POINTER_GAP : pointY - POINTER_GAP - height, screen);
            }
            case Anchor.Centred(Area area) -> place(area.x() + (area.width() - width) / 2, area.y() + (area.height() - height) / 2, screen);
        }
        int inner = left + PADDING;
        field.setPosition(inner, top + PADDING);
        ribbonLeft = inner + ARROW;
        ribbonTop = top + ribbonOffset;
        sizeButton = new Area(inner, top + letteringOffset + (SLOT - BUTTON) / 2, BUTTON, BUTTON);
        int spacingWidth = MarkerArt.CHECKBOX + LABEL_GAP + font.width(spacedLabel);
        spacingRow = new Area(inner + INNER_WIDTH - spacingWidth, top + letteringOffset + (SLOT - MarkerArt.CHECKBOX) / 2, spacingWidth, MarkerArt.CHECKBOX);
        preview = new Area(sizeButton.right() + ROW_GAP, top + letteringOffset, spacingRow.x() - 2 * ROW_GAP - sizeButton.right(), SLOT);
        colourRow = editable ? new Area(inner, top + colourOffset, INNER_WIDTH, colourHeight) : Area.EMPTY;
        notesRow = noted ? new Area(inner, top + notesOffset, INNER_WIDTH, notes.height()) : Area.EMPTY;
        actions = new Area(inner, top + y, INNER_WIDTH, BUTTON);
    }

    private void place(int wantedLeft, int wantedTop, Area screen) {
        left = Math.clamp(wantedLeft, screen.x() + SCREEN_MARGIN, Math.max(screen.x() + SCREEN_MARGIN, screen.right() - width - SCREEN_MARGIN));
        top = Math.clamp(wantedTop, screen.y() + SCREEN_MARGIN, Math.max(screen.y() + SCREEN_MARGIN, screen.bottom() - height - SCREEN_MARGIN));
    }

    private static JournalIcon visibilityIcon(Visibility visibility) {
        return switch (visibility) {
            case PRIVATE -> JournalIcon.PRIVATE;
            case TEAM -> JournalIcon.TEAM;
            case PUBLIC -> JournalIcon.PUBLIC;
        };
    }

    private static @Nullable Component latest(@Nullable Component shown, @Nullable Component next) {
        return next != null ? next : shown;
    }

    private boolean inside(double mouseX, double mouseY) {
        return mouseX >= left && mouseX < left + width && mouseY >= top && mouseY < top + height;
    }

    private @Nullable Component renderRibbon(GuiGraphics graphics) {
        JournalControls controls = JournalGui.controls();
        Component tooltip = null;
        Area backArea = new Area(ribbonLeft - ARROW, ribbonTop, ARROW, SLOT);
        Area forwardArea = new Area(ribbonLeft + VISIBLE * SLOT, ribbonTop, ARROW, SLOT);
        controls.artButton(graphics, backArea, scroll > 0, false, () -> scrollRibbon(-1)).draw(graphics, MarkerArt.RIBBON_BACK);
        controls.artButton(graphics, forwardArea, scroll < maxScroll(), false,
                () -> scrollRibbon(1)).draw(graphics, MarkerArt.RIBBON_FORWARD);
        for (int i = 0; i < VISIBLE && scroll + i < types.size(); i++) {
            int index = scroll + i;
            MarkerType candidate = types.get(index);
            Area slot = new Area(ribbonLeft + i * SLOT, ribbonTop, SLOT, SLOT);
            JournalButton button = controls.artButton(graphics, slot, editable, candidate.id().equals(type), () -> pickType(index));
            button.draw(graphics, (slotGraphics, slotButton) -> renderSlot(slotGraphics, slotButton, candidate));
            if (button.hovered()) tooltip = candidate.name();
        }
        return tooltip;
    }

    private void renderSlot(GuiGraphics graphics, JournalButton button, MarkerType candidate) {
        Area slot = button.area();
        int inset = (SLOT - JournalSprites.ICON_SIZE) / 2;
        ButtonStyle.drawFrame(graphics, slot, button.selected(), button.hovered());
        if (candidate.icon() == null) {
            MarkerArt.textGlyph(graphics, new Area(slot.x() + inset, slot.y() + inset, JournalSprites.ICON_SIZE, JournalSprites.ICON_SIZE), MarkerArt.letteringColour(color));
        } else {
            MarkerArt.icon(graphics, candidate.icon(), color, slot.x() + inset, slot.y() + inset, JournalSprites.ICON_SIZE);
        }
    }

    private @Nullable Component renderLettering(GuiGraphics graphics) {
        JournalControls controls = JournalGui.controls();
        Component tooltip = null;
        JournalButton sizeToggle = controls.artButton(graphics, sizeButton, editable, false, this::cycleSize);
        sizeToggle.draw(graphics, this::renderSize);
        if (sizeToggle.hovered()) {
            tooltip = Component.translatable("marker.wanderers_journal.popup.size", Component.translatable("marker.wanderers_journal.size." + SIZE_NAMES[size]));
        }
        boolean previewHovered = controls.region(graphics, preview);
        if (editable && (previewHovered || turning)) ButtonStyle.HOVER_FRAME.draw(graphics, preview);
        if (previewHovered) {
            tooltip = Component.translatable(editable ? "marker.wanderers_journal.popup.angle" : "marker.wanderers_journal.popup.angle_fixed", angle * Marker.ANGLE_STEP_DEGREES);
        }
        renderPreview(graphics);
        MarkerArt.checkbox(graphics, controls.artButton(graphics, spacingRow, editable, false, this::toggleSpaced), spaced);
        graphics.drawString(font, spacedLabel, spacingRow.x() + MarkerArt.CHECKBOX + LABEL_GAP, spacingRow.y() + (MarkerArt.CHECKBOX - font.lineHeight) / 2 + 1, editable ? JournalPalette.INK : JournalPalette.INK_FADED, false);
        return tooltip;
    }

    private void renderSize(GuiGraphics graphics, JournalButton button) {
        button.drawFrame(graphics);
        Area area = button.area();
        Component letter = Component.translatable("marker.wanderers_journal.size." + SIZE_NAMES[size] + ".letter");
        graphics.drawString(font, letter, area.x() + (area.width() - font.width(letter) + 1) / 2, area.y() + (area.height() - font.lineHeight) / 2 + 1, editable ? JournalPalette.INK : JournalPalette.INK_FADED, false);
    }

    private void renderPreview(GuiGraphics graphics) {
        String label = field.getValue().trim();
        String text = label.isEmpty() ? MarkerTypes.get(type).name().getString() : label;
        int textWidth = MarkerArt.letteringWidth(font, text, spaced);
        float radians = angle * Marker.ANGLE_STEP_DEGREES * Mth.DEG_TO_RAD;
        float cos = Math.abs(Mth.cos(radians));
        float sin = Math.abs(Mth.sin(radians));
        float boundsWidth = textWidth * cos + LETTER_HEIGHT * sin;
        float boundsHeight = textWidth * sin + LETTER_HEIGHT * cos;
        float scale = Math.min(1.0f, Math.min((preview.width() - 2 * PREVIEW_PADDING) / boundsWidth, (preview.height() - 2 * PREVIEW_PADDING) / boundsHeight));
        graphics.pose().pushPose();
        JournalGui.translate(graphics, preview.x() + preview.width() / 2.0f, preview.y() + preview.height() / 2.0f);
        JournalGui.rotate(graphics, angle * Marker.ANGLE_STEP_DEGREES);
        JournalGui.scale(graphics, scale, scale);
        MarkerArt.lettering(graphics, font, text, -textWidth / 2, -LETTER_HEIGHT / 2, label.isEmpty() ? JournalPalette.INK_FADED : MarkerArt.letteringColour(color), spaced);
//#if MC < 26.1
        graphics.flush();
//#endif
        graphics.pose().popPose();
    }

    private @Nullable Component renderColours(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        JournalControls controls = JournalGui.controls();
        color.ifPresentOrElse(colours::show, colours::clear);
        JournalButton own = controls.artButton(graphics, new Area(colourRow.x(), colourRow.y(), BUTTON, BUTTON), true, color.isEmpty(), this::useTypeColours);
        own.draw(graphics, this::renderTypeColours);
        Component tooltip = own.hovered() ? Component.translatable("marker.wanderers_journal.popup.type_colours") : null;
        JournalButton toggle = controls.artButton(graphics, new Area(colourRow.right() - BUTTON, colourRow.y(), BUTTON, BUTTON), true, palette, this::togglePalette);
        toggle.draw(graphics, JournalIcon.PALETTE.framed());
        if (toggle.hovered()) tooltip = Component.translatable("stroke.wanderers_journal.toolbar.picker");
        int colourLeft = colourRow.x() + BUTTON + GAP;
        if (!palette) {
            return latest(tooltip, colours.renderSliders(graphics, colourLeft, colourRow.y() + (BUTTON - ColourPicker.SLIDERS_HEIGHT) / 2, COLOUR_WIDTH));
        }
        tooltip = latest(tooltip, colours.renderPicker(graphics, colourLeft, colourRow.y(), COLOUR_WIDTH, PALETTE_HEIGHT));
        return latest(tooltip, colours.renderField(graphics, colourLeft, colourRow.y() + PALETTE_HEIGHT + ROW_GAP, mouseX, mouseY, partialTick));
    }

    private void renderTypeColours(GuiGraphics graphics, JournalButton button) {
        button.drawFrame(graphics);
        ResourceLocation icon = MarkerTypes.get(type).icon();
        if (icon == null) MarkerArt.textGlyph(graphics, button.area(), JournalPalette.INK);
        else JournalSprites.centeredIcon(graphics, icon, button.area());
    }

    private @Nullable Component renderCost(GuiGraphics graphics, int right) {
        Marker marker = current();
        int cost = ClientMarkers.ink().cost(Minecraft.getInstance().player, existing ? draft : null, marker);
        if (cost == 0) return null;
        ItemStack journal = JournalItems.find(Minecraft.getInstance().player);
        int remaining = journal.isEmpty() ? 0 : JournalInk.remaining(journal, marker.inkRgb());
        String text = "-" + JournalInk.drops(cost);
        int textX = right - font.width(text);
        graphics.drawString(font, text, textX, actions.y() + (BUTTON - font.lineHeight) / 2 + 1, remaining < cost ? JournalPalette.INK_RED : JournalPalette.INK, false);
        boolean hovered = JournalGui.controls().region(graphics, new Area(textX, actions.y(), font.width(text), BUTTON));
        return hovered ? Component.translatable(existing ? "marker.wanderers_journal.popup.ink_recolor" : "marker.wanderers_journal.popup.ink_create", JournalInk.drops(cost), JournalInk.drops(remaining)) : null;
    }

    private @Nullable Component renderActions(GuiGraphics graphics) {
        JournalControls controls = JournalGui.controls();
        Component tooltip = null;
        int pinX;
        if (editable && ServerJournal.present()) {
            JournalButton button = controls.artButton(graphics, new Area(actions.x(), actions.y(), BUTTON, BUTTON), this::cycleVisibility);
            button.draw(graphics, visibilityIcon(visibility).framed());
            if (button.hovered()) tooltip = visibilityText();
            pinX = actions.x() + BUTTON + ROW_GAP;
        } else if (editable) {
            pinX = actions.x();
        } else {
            pinX = actions.right() - closeActions.width() - ROW_GAP - (targetShown() ? 2 * BUTTON + ROW_GAP : BUTTON);
            Component owner = WanderersJournal.text("markers.detail.owner", MarkerText.owner(draft));
            graphics.drawString(font, font.split(owner, pinX - ROW_GAP - actions.x()).getFirst(), actions.x(), actions.y() + (BUTTON - font.lineHeight) / 2 + 1, JournalPalette.INK, false);
        }
        boolean available = pinAvailable();
        JournalButton pin = controls.artButton(graphics, new Area(pinX, actions.y(), BUTTON, BUTTON), available, pinned, this::togglePin);
        pin.draw(graphics, MarkerArt::pin);
        if (pin.hovered()) {
            tooltip = Component.translatable(available ? "marker.wanderers_journal.popup.pin" : "marker.wanderers_journal.popup.pin_full", MarkerRules.MAX_PINS);
        }
        if (targetShown()) tooltip = latest(tooltip, renderTarget(graphics, pinX + BUTTON + ROW_GAP));
        if (editable) tooltip = latest(tooltip, renderCost(graphics, actions.right() - closeActions.width() - ROW_GAP));
        return latest(tooltip, closeActions.render(graphics, actions, ButtonLayout.Anchor.TOP_RIGHT));
    }

    private boolean targetShown() {
        return existing && ClientModules.enabled(JournalModule.TARGET);
    }

    private @Nullable Component renderTarget(GuiGraphics graphics, int x) {
        JournalButton button = JournalGui.controls().artButton(graphics, new Area(x, actions.y(), BUTTON, BUTTON), true, MarkerTarget.is(draft.id()), this::toggleTarget);
        button.draw(graphics, JournalIcon.TARGET.glyph());
        return button.hovered() ? MarkerTarget.toggleText(draft, Minecraft.getInstance().level.dimension()) : null;
    }

    private boolean lettering() {
        return MarkerTypes.get(type).text();
    }

    private void recolour(int rgb) {
        color = Optional.of(rgb);
    }

    private void useTypeColours() {
        color = Optional.empty();
        JournalSounds.select();
    }

    private void togglePalette() {
        palette = !palette;
        if (!palette && colours.field().isFocused()) focus(Input.NAME);
        colours.hide();
        JournalSounds.toggle();
    }

    private void cycleSize() {
        size = (size + 1) % Marker.SIZES;
        JournalSounds.toggle();
    }

    private void turn(int steps) {
        angle = Math.floorMod(angle + steps, Marker.ANGLES);
        JournalSounds.toggle();
    }

    private void toggleSpaced() {
        spaced = !spaced;
        JournalSounds.toggle();
    }

    private boolean overRibbon(double mouseX, double mouseY) {
        return mouseX >= ribbonLeft - ARROW && mouseX < ribbonLeft + VISIBLE * SLOT + ARROW && mouseY >= ribbonTop && mouseY < ribbonTop + SLOT;
    }

    private void scrollRibbon(int step) {
        int next = Math.clamp(scroll + step, 0, maxScroll());
        if (next == scroll) return;
        scroll = next;
        JournalSounds.page();
    }

    private void pickType(int index) {
        boolean twice = index == lastPick && Util.getMillis() - lastPickTime <= MarkerOverlay.DOUBLE_CLICK_MILLIS;
        type = types.get(index).id();
        lastPick = index;
        lastPickTime = Util.getMillis();
        JournalSounds.select();
        if (twice) confirm();
    }

    private int maxScroll() {
        return Math.max(0, types.size() - VISIBLE);
    }

    private int selectedIndex() {
        for (int i = 0; i < types.size(); i++) if (types.get(i).id().equals(type)) return i;
        return 0;
    }

    private Component visibilityText() {
        return Component.translatable("marker.wanderers_journal.popup.visibility", Component.translatable("marker.wanderers_journal.visibility." + visibility.getSerializedName()));
    }

    private Component cancelText() {
        return Component.translatable(editable ? "marker.wanderers_journal.popup.cancel" : "marker.wanderers_journal.popup.close");
    }

    private Component confirmText() {
        return Component.translatable(existing ? "marker.wanderers_journal.popup.save" : "marker.wanderers_journal.popup.place");
    }

    private boolean pinAvailable() {
        return pinned || !ClientMarkers.pinsFull();
    }

    private void togglePin() {
        if (!pinAvailable()) return;
        pinned = !pinned;
        if (!editable) ClientMarkers.setPinned(draft.id(), pinned);
        JournalSounds.toggle();
    }

    private void toggleTarget() {
        MarkerTarget.toggle(draft);
        JournalSounds.toggle();
    }

    private void cycleVisibility() {
        visibility = visibility.next();
        JournalSounds.toggle();
    }

    private void cancel() {
        JournalSounds.cancel();
        closed = true;
    }

    private void confirm() {
        Marker marker = current();
        if (!Pen.inked(marker.inkRgb(), ClientMarkers.ink().cost(Minecraft.getInstance().player, existing ? draft : null, marker))) {
            return;
        }
        ClientMarkers.save(marker);
        if (pinned != ClientMarkers.isPinned(marker.id())) ClientMarkers.setPinned(marker.id(), pinned);
        if (existing) JournalSounds.save();
        else {
            JournalSounds.place();
            MarkerEditor.remember(marker.type());
        }
        closed = true;
    }

    private void delete() {
        ClientMarkers.delete(draft);
        JournalSounds.delete();
        closed = true;
    }

    private enum Input {
        NAME,
        NOTES,
        HEX
    }

    sealed interface Anchor {

        record Point(int x, int y) implements Anchor {
        }

        record Centred(Area area) implements Anchor {
        }
    }
}
