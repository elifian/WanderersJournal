package dev.elifian.journal.common.network.s2c;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.module.JournalModule;
import io.netty.buffer.ByteBuf;
import java.util.Set;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ModulesSyncS2CPacket(Set<JournalModule> modules) implements CustomPacketPayload {

    public static final Type<ModulesSyncS2CPacket> TYPE = new Type<>(WanderersJournal.id("modules_sync"));
    public static final StreamCodec<ByteBuf, ModulesSyncS2CPacket> STREAM_CODEC = JournalModule.SET_STREAM_CODEC.map(ModulesSyncS2CPacket::new, ModulesSyncS2CPacket::modules);

    @Override
    public Type<ModulesSyncS2CPacket> type() {
        return TYPE;
    }
}
