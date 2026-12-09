package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.api.JournalPalette;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.MultilineTextField;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.util.StringUtil;
//#if MC >= 26.1
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.client.input.KeyEvent;
//#else
import net.minecraft.client.gui.screens.Screen;
//#endif

public final class TextArea {

    public static final int LINE_PITCH = 11;
    private static final int SELECTION = 0x402E2021;
    private static final long BLINK_MILLIS = 300L;

    private final Font font = JournalFonts.font();
    private final MultilineTextField text;
    private final int width;
    private final int maxLines;
    private final Component hint;
    private final List<Span> spans = new ArrayList<>();
    private Area area = Area.EMPTY;
    private boolean focused;
    private boolean dragging;
    private int scroll;
    private int anchor;

    public TextArea(int width, int maxLines, int limit, Component hint) {
        this.width = width;
        this.maxLines = maxLines;
        this.hint = hint;
        text = new MultilineTextField(font, width - 1);
        text.setCharacterLimit(limit);
        text.setValueListener(this::reflow);
        text.setCursorListener(this::follow);
        reflow("");
    }

    public int height() {
        return Math.min(spans.size(), maxLines) * LINE_PITCH;
    }

    public String value() {
        return text.value();
    }

    public void setValue(String value) {
        text.setValue(value);
        settle();
        scroll = 0;
    }

    public boolean focused() {
        return focused;
    }

    public void setFocused(boolean focused) {
        this.focused = focused;
    }

    public void render(GuiGraphics graphics, int left, int top) {
        area = new Area(left, top, width, height());
        String value = text.value();
        if (value.isEmpty() && !focused) {
            graphics.drawString(font, hint, left, top + 1, JournalPalette.INK_FADED, false);
            return;
        }
        int cursor = text.cursor();
        int selectionStart = text.hasSelection() ? Math.min(anchor, cursor) : cursor;
        int selectionEnd = text.hasSelection() ? Math.max(anchor, cursor) : cursor;
        int cursorLine = cursorLine();
        boolean caret = focused && Util.getMillis() / BLINK_MILLIS % 2 == 0;
        for (int row = 0; row < Math.min(spans.size(), maxLines); row++) {
            int y = top + row * LINE_PITCH;
            int index = scroll + row;
            Span line = spans.get(index);
            int from = Math.max(selectionStart, line.begin());
            int to = Math.min(selectionEnd, line.end());
            if (focused && from < to) {
                graphics.fill(left + font.width(value.substring(line.begin(), from)), y, left + font.width(value.substring(line.begin(), to)), y + font.lineHeight, SELECTION);
            }
            graphics.drawString(font, value.substring(line.begin(), line.end()), left, y + 1, JournalPalette.INK, false);
            if (!caret || index != cursorLine) continue;
            int cursorX = left + font.width(value.substring(line.begin(), Math.clamp(cursor, line.begin(), line.end())));
            graphics.fill(cursorX, y, cursorX + 1, y + font.lineHeight, JournalPalette.INK);
        }
    }

    public boolean contains(double x, double y) {
        return area.contains(x, y);
    }

    public boolean mouseClicked(double x, double y) {
        if (!area.contains(x, y)) return false;
        text.setSelecting(Screen.hasShiftDown());
        seek(x, y);
        settle();
        dragging = true;
        return true;
    }

    public boolean mouseDragged(double x, double y) {
        if (!dragging) return false;
        text.setSelecting(true);
        seek(x, y);
        text.setSelecting(false);
        return true;
    }

    public void mouseReleased() {
        dragging = false;
    }

    public void scroll(int steps) {
        scroll = Math.clamp(scroll + steps, 0, Math.max(0, spans.size() - maxLines));
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
//#if MC >= 26.1
        //$$ KeyEvent event = WidgetClicks.key(keyCode, scanCode, modifiers);
//#endif
//#if MC >= 26.1
        //$$ boolean used = text.keyPressed(event);
//#else
        boolean used = text.keyPressed(keyCode);
//#endif
//#if MC >= 26.1
        //$$ boolean selectAll = event.isSelectAll();
//#else
        boolean selectAll = Screen.isSelectAll(keyCode);
//#endif
        if (selectAll) anchor = 0;
        else settle();
        return used;
    }

    public void charTyped(char codePoint) {
        if (!StringUtil.isAllowedChatCharacter(codePoint)) return;
        text.insertText(Character.toString(codePoint));
        settle();
    }

    private void settle() {
        if (!text.hasSelection()) anchor = text.cursor();
    }

    private void seek(double x, double y) {
        int line = Math.min(Math.max(scroll + Mth.floor((y - area.y()) / LINE_PITCH), 0), spans.size() - 1);
        text.seekCursorToPoint(x - area.x(), line * font.lineHeight + font.lineHeight / 2.0);
    }

    private void reflow(String value) {
        spans.clear();
        if (value.isEmpty()) {
            spans.add(new Span(0, 0));
        } else {
            font.getSplitter().splitLines(value, width - 1, Style.EMPTY, false, (style, begin, end) -> spans.add(new Span(begin, end)));
        }
        if (value.endsWith("\n")) spans.add(new Span(value.length(), value.length()));
        scroll = Math.clamp(scroll, 0, Math.max(0, spans.size() - maxLines));
    }

    private void follow() {
        int line = cursorLine();
        scroll = Math.min(Math.max(scroll, line - maxLines + 1), line);
    }

    /** The vanilla line lookup returns -1 for a cursor in the whitespace a wrap drops; such a cursor belongs to the line before. */
    private int cursorLine() {
        int cursor = text.cursor();
        int line = 0;
        while (line + 1 < spans.size() && spans.get(line + 1).begin() <= cursor) line++;
        return line;
    }

    private record Span(int begin, int end) {
    }
}
