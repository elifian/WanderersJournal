package dev.elifian.journal.common.marker;

import dev.elifian.journal.common.item.ink.JournalInk;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

public record MarkerInk(int create, int recolor) {

    public static final MarkerInk NONE = new MarkerInk(0, 0);
    public static final StreamCodec<ByteBuf, MarkerInk> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MarkerInk::create,
            ByteBufCodecs.VAR_INT, MarkerInk::recolor,
            MarkerInk::new);

    public int cost(Player player, @Nullable Marker existing, Marker marker) {
        if (JournalInk.free(player)) return 0;
        if (existing == null) return create;
        return marker.color().isPresent() && !marker.color().equals(existing.color()) ? recolor : 0;
    }
}
