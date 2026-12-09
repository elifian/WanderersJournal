package dev.elifian.journal.common.client.gui;

public record Spread(Area left, Area right) {

    public static final int GUTTER = 16;

    public static Spread of(Area bounds) {
        int pageWidth = (bounds.width() - GUTTER) / 2;
        return new Spread(new Area(bounds.x(), bounds.y(), pageWidth, bounds.height()), new Area(bounds.right() - pageWidth, bounds.y(), pageWidth, bounds.height()));
    }

    public Area page(int index) {
        return index % 2 == 0 ? left : right;
    }
}
