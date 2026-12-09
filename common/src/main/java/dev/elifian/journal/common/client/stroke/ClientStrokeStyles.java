package dev.elifian.journal.common.client.stroke;

import dev.elifian.journal.common.network.s2c.StrokeStylesS2CPacket;
import dev.elifian.journal.common.stroke.StrokeStyle;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

public final class ClientStrokeStyles {

    private static List<StrokeStyle> styles = StrokeStyle.BUILT_IN;

    private ClientStrokeStyles() {
    }

    public static void accept(StrokeStylesS2CPacket sync) {
        styles = sync.styles();
    }

    public static void clear() {
        styles = StrokeStyle.BUILT_IN;
    }

    public static StrokeStyle get(ResourceLocation id) {
        for (StrokeStyle style : styles) if (style.id().equals(id)) return style;
        return StrokeStyle.SOLID;
    }

    public static ResourceLocation next(ResourceLocation id) {
        for (int i = 0; i < styles.size(); i++) {
            if (styles.get(i).id().equals(id)) return styles.get((i + 1) % styles.size()).id();
        }
        return styles.getFirst().id();
    }
}
