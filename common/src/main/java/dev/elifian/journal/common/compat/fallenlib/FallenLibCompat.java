//#file-if MC < 26.1
package dev.elifian.journal.common.compat.fallenlib;

import dev.elifian.journal.common.client.hud.MinimapEditor;
import studio.thefallen.elifian.common.api.tip.client.TipAreas;

public final class FallenLibCompat {

    private FallenLibCompat() {
    }

    public static void install() {
        TipAreas.register(FallenLibCompat::minimapArea);
    }

    private static TipAreas.Rect minimapArea() {
        if (!MinimapEditor.placed()) return null;
        return new TipAreas.Rect(MinimapEditor.left(), MinimapEditor.top(), MinimapEditor.left() + MinimapEditor.width(), MinimapEditor.top() + MinimapEditor.height());
    }
}
