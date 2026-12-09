package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.notice.JournalNotice;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record NoticeS2CPacket(JournalNotice.Kind kind, Component text) implements CustomPacketPayload {

    public static final Type<NoticeS2CPacket> TYPE = new Type<>(WanderersJournal.id("notice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, NoticeS2CPacket> STREAM_CODEC = StreamCodec.composite(JournalNotice.Kind.STREAM_CODEC, NoticeS2CPacket::kind, ComponentSerialization.STREAM_CODEC, NoticeS2CPacket::text, NoticeS2CPacket::new);

    @Override
    public Type<NoticeS2CPacket> type() {
        return TYPE;
    }
}
