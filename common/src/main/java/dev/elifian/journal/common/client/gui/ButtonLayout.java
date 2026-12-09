package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.client.hotkey.Hotkey;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

public sealed interface ButtonLayout permits ButtonLayout.Button, ButtonLayout.Row {

    boolean shown();

    int width();

    int height();

    @Nullable Component render(GuiGraphics graphics, int x, int y);

    default @Nullable Component render(GuiGraphics graphics, Area area, Anchor anchor) {
        return render(graphics, anchor.right ? area.right() - width() : area.x(), area.y());
    }

    static Button button(int size, JournalButton.Art art, Supplier<Component> tooltip, Runnable press) {
        return new Button(size, art, tooltip, null, () -> true, () -> true, () -> false, press);
    }

    static Row row(Direction direction, int gap, ButtonLayout... children) {
        return new Row(direction, gap, List.of(children));
    }

    enum Anchor {
        TOP_LEFT(false),
        TOP_RIGHT(true);

        private final boolean right;

        Anchor(boolean right) {
            this.right = right;
        }
    }

    enum Direction {
        RIGHT,
        LEFT
    }

    record Button(int size, JournalButton.Art art, Supplier<Component> tooltip, @Nullable Hotkey hotkey, BooleanSupplier isShown, BooleanSupplier isEnabled, BooleanSupplier isSelected, Runnable press) implements ButtonLayout {

        public Button hotkey(Hotkey key) {
            return new Button(size, art, tooltip, key, isShown, isEnabled, isSelected, press);
        }

        public Button shownWhen(BooleanSupplier shown) {
            return new Button(size, art, tooltip, hotkey, shown, isEnabled, isSelected, press);
        }

        public Button enabledWhen(BooleanSupplier enabled) {
            return new Button(size, art, tooltip, hotkey, isShown, enabled, isSelected, press);
        }

        public Button selectedWhen(BooleanSupplier selected) {
            return new Button(size, art, tooltip, hotkey, isShown, isEnabled, selected, press);
        }

        @Override
        public boolean shown() {
            return isShown.getAsBoolean();
        }

        @Override
        public int width() {
            return size;
        }

        @Override
        public int height() {
            return size;
        }

        @Override
        public @Nullable Component render(GuiGraphics graphics, int x, int y) {
            JournalButton button = JournalGui.controls().artButton(graphics, new Area(x, y, size, size), isEnabled.getAsBoolean(), isSelected.getAsBoolean(), press);
            button.draw(graphics, art);
            if (!button.hovered()) return null;
            return hotkey == null ? tooltip.get() : hotkey.hint(tooltip.get());
        }
    }

    record Row(Direction direction, int gap, List<ButtonLayout> children) implements ButtonLayout {

        @Override
        public boolean shown() {
            for (ButtonLayout child : children) if (child.shown()) return true;
            return false;
        }

        @Override
        public int width() {
            int width = -gap;
            for (ButtonLayout child : children) if (child.shown()) width += child.width() + gap;
            return Math.max(0, width);
        }

        @Override
        public int height() {
            int height = 0;
            for (ButtonLayout child : children) if (child.shown()) height = Math.max(height, child.height());
            return height;
        }

        @Override
        public @Nullable Component render(GuiGraphics graphics, int x, int y) {
            Component tooltip = null;
            int cursor = direction == Direction.RIGHT ? x : x + width();
            for (ButtonLayout child : children) {
                if (!child.shown()) continue;
                int width = child.width();
                if (direction == Direction.LEFT) cursor -= width;
                Component hovered = child.render(graphics, cursor, y);
                if (hovered != null) tooltip = hovered;
                cursor += direction == Direction.RIGHT ? width + gap : -gap;
            }
            return tooltip;
        }
    }
}
