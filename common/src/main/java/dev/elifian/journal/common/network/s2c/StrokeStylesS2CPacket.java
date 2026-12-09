package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.stroke.StrokeStyle;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record StrokeStylesS2CPacket(List<StrokeStyle> styles) implements CustomPacketPayload {

    public static final Type<StrokeStylesS2CPacket> TYPE = new Type<>(WanderersJournal.id("stroke_styles"));
    public static final StreamCodec<ByteBuf, StrokeStylesS2CPacket> STREAM_CODEC = StreamCodec.composite(StrokeStyle.STREAM_CODEC.apply(ByteBufCodecs.list()), StrokeStylesS2CPacket::styles, StrokeStylesS2CPacket::new);

    @Override
    public Type<StrokeStylesS2CPacket> type() {
        return TYPE;
    }
}
