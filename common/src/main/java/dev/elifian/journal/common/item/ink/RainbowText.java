package dev.elifian.journal.common.item.ink;

import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;

public final class RainbowText {

    private static final float CHARACTER_HUE = 0.09f;
    private static final float DRIFT_MILLIS = 3000.0f;

    private RainbowText() {
    }

    public static int color(float hue) {
        return Mth.hsvToRgb(hue - Mth.floor(hue), 0.38f, 1.0f);
    }

    public static MutableComponent of(String text) {
        MutableComponent word = Component.empty();
        float drift = (Util.getMillis() % (long) DRIFT_MILLIS) / DRIFT_MILLIS;
        for (int i = 0; i < text.length(); i++) {
            word.append(Component.literal(String.valueOf(text.charAt(i))).withStyle(Style.EMPTY.withColor(color(drift + i * CHARACTER_HUE))));
        }
        return word;
    }
}
