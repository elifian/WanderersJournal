package dev.elifian.journal.common.client.gui;

public enum ButtonState {
    IDLE,
    HOVERED,
    DISABLED;

    public static ButtonState of(boolean enabled, boolean hovered) {
        return !enabled ? DISABLED : hovered ? HOVERED : IDLE;
    }
}
