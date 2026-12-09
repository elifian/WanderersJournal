package dev.elifian.journal.common.client.gui;

import it.unimi.dsi.fastutil.objects.Object2FloatOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import org.jetbrains.annotations.Nullable;

public final class JournalControls {

    public static final int NO_POINTER = -10000;

    private static final float NANOS_PER_SECOND = 1.0e9f;
    private static final float LONGEST_FRAME_SECONDS = 0.1f;

    private final List<Control> frame = new ArrayList<>();
    private int modalFrom;
    private @Nullable Control hot;
    private boolean live;
    private boolean inert;
    private @Nullable EditBox focused;
    private ButtonStyle style;
    private ButtonStyle layerStyle;
    private Object2FloatOpenHashMap<Area> lifts = new Object2FloatOpenHashMap<>();
    private Object2FloatOpenHashMap<Area> liftsDrawn = new Object2FloatOpenHashMap<>();
    private long frameNanos;
    private float frameSeconds;
    private @Nullable Area pressed;
    private long pressNanos;

    public void setStyle(ButtonStyle value) {
        style = value;
        layerStyle = value;
    }

    public ButtonStyle style() {
        return style;
    }

    public void beginFrame(double mouseX, double mouseY, boolean live) {
        this.live = live;
        hot = live ? topmost(mouseX, mouseY) : null;
        frame.clear();
        modalFrom = 0;
        long now = Util.getNanos();
        frameSeconds = Math.min((now - frameNanos) / NANOS_PER_SECOND, LONGEST_FRAME_SECONDS);
        frameNanos = now;
        Object2FloatOpenHashMap<Area> faded = lifts;
        lifts = liftsDrawn;
        liftsDrawn = faded;
        liftsDrawn.clear();
    }

    public JournalButton artButton(GuiGraphics graphics, Area area, boolean enabled, boolean selected, Runnable press) {
        boolean hovered = add(graphics, area, enabled ? press : null, null);
        float level = lifts.getFloat(area);
        level = hovered && enabled ? Math.min(1.0f, level + frameSeconds / layerStyle.hoverRiseSeconds()) : Math.max(0.0f, level - frameSeconds / layerStyle.hoverFallSeconds());
        if (level > 0.0f) liftsDrawn.put(area, level);
        float squish = area.equals(pressed) ? layerStyle.squish((frameNanos - pressNanos) / NANOS_PER_SECOND / layerStyle.pressSeconds()) : 0.0f;
        float lift = layerStyle.lift(level);
        return new JournalButton(area, enabled, hovered, selected, lift * ButtonStyle.widen(squish), lift * (1.0f - squish));
    }

    public JournalButton artButton(GuiGraphics graphics, Area area, Runnable press) {
        return artButton(graphics, area, true, false, press);
    }

    public void press(Area area) {
        pressed = area;
        pressNanos = Util.getNanos();
    }

    public boolean button(GuiGraphics graphics, Area area, boolean enabled, Runnable press) {
        return add(graphics, area, enabled ? press : null, null);
    }

    public boolean button(GuiGraphics graphics, Area area, Runnable press) {
        return add(graphics, area, press, null);
    }

    public boolean region(GuiGraphics graphics, Area area) {
        return add(graphics, area, null, null);
    }

    public boolean field(GuiGraphics graphics, Area area, EditBox field) {
        return add(graphics, area, null, field);
    }

    public boolean typing() {
        return focused != null && focused.isFocused();
    }

    public void focus(EditBox field) {
        if (focused != null && focused != field) focused.setFocused(false);
        focused = field;
        field.setFocused(true);
    }

    public void modal() {
        modalFrom = frame.size();
    }

    public <T> T styled(ButtonStyle buttons, Supplier<T> layer) {
        ButtonStyle outer = layerStyle;
        layerStyle = buttons;
        T drawn = layer.get();
        layerStyle = outer;
        return drawn;
    }

    public void inert(Runnable layer) {
        inert = true;
        layer.run();
        inert = false;
    }

    public boolean click(double mouseX, double mouseY) {
        if (!live) return false;
        Control target = topmost(mouseX, mouseY);
        EditBox field = target == null ? null : target.field();
        if (focused != null && focused != field) focused.setFocused(false);
        focused = field;
        if (field != null) field.setFocused(true);
        if (target == null || target.press() == null) return false;
        press(target.area());
        target.press().run();
        return true;
    }

    private boolean add(GuiGraphics graphics, Area area, @Nullable Runnable press, @Nullable EditBox field) {
        if (inert) return false;
        Control control = new Control(area, JournalGui.onScreen(graphics, area), press, field);
        frame.add(control);
        return hot != null && hot.bounds().equals(control.bounds());
    }

    private @Nullable Control topmost(double mouseX, double mouseY) {
        for (int i = frame.size() - 1; i >= modalFrom; i--) {
            Control control = frame.get(i);
            if (control.bounds().contains(mouseX, mouseY)) return control;
        }
        return null;
    }

    private record Control(Area area, Area bounds, @Nullable Runnable press, @Nullable EditBox field) {
    }
}
