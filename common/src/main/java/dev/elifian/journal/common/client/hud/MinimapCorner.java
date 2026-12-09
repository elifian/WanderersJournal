package dev.elifian.journal.common.client.hud;

public enum MinimapCorner {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_RIGHT,
    BOTTOM_LEFT;

    public boolean right() {
        return this == TOP_RIGHT || this == BOTTOM_RIGHT;
    }

    public boolean bottom() {
        return this == BOTTOM_RIGHT || this == BOTTOM_LEFT;
    }
}
