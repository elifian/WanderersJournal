package dev.elifian.journal.common.notice;

import dev.elifian.journal.common.network.NetworkProtocol;
import dev.elifian.journal.common.network.s2c.NoticeS2CPacket;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;

public final class JournalNotice {

    private JournalNotice() {
    }

    public static void send(ServerPlayer player, Kind kind, Component text) {
        NetworkProtocol.send(player, new NoticeS2CPacket(kind, text));
    }

    public enum Kind {
        JOURNAL(Tone.REFUSAL),
        INK(Tone.REFUSAL),
        MARKERS(Tone.REFUSAL),
        LINES(Tone.REFUSAL),
        SCRAPS(Tone.REFUSAL),
        MAP(Tone.QUIET),
        RUMOR(Tone.CHIME),
        TARGET(Tone.CHIME);

        public static final StreamCodec<ByteBuf, Kind> STREAM_CODEC = ByteBufCodecs.idMapper(ByIdMap.continuous(Kind::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Kind::ordinal);

        private final Tone tone;

        Kind(Tone tone) {
            this.tone = tone;
        }

        public Tone tone() {
            return tone;
        }

        public String key() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Tone {
        REFUSAL,
        CHIME,
        QUIET
    }
}
