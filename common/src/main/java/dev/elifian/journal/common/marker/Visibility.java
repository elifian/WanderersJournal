package dev.elifian.journal.common.marker;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

public enum Visibility implements StringRepresentable {
    PRIVATE("private"),
    TEAM("team"),
    PUBLIC("public");

    public static final Codec<Visibility> CODEC = StringRepresentable.fromEnum(Visibility::values);
    public static final StreamCodec<ByteBuf, Visibility> STREAM_CODEC = ByteBufCodecs.idMapper(index -> values()[index], Visibility::ordinal);

    private final String name;

    Visibility(String name) {
        this.name = name;
    }

    public Visibility next() {
        return values()[(ordinal() + 1) % values().length];
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
