package dev.elifian.journal.common.api;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.Level;

/** The weather over a level; snow counts as rain. */
public enum Weather implements StringRepresentable {
    CLEAR,
    RAIN,
    THUNDER;

    public static final Codec<Weather> CODEC = StringRepresentable.fromEnum(Weather::values);

    public static Weather of(Level level) {
        if (level.isThundering()) return THUNDER;
        return level.isRaining() ? RAIN : CLEAR;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
