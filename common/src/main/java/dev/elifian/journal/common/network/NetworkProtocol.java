package dev.elifian.journal.common.network;

import dev.elifian.journal.common.album.AlbumService;
import dev.elifian.journal.common.bestiary.BestiaryService;
import dev.elifian.journal.common.config.SettingsService;
import dev.elifian.journal.common.find.FindService;
import dev.elifian.journal.common.item.JournalReadings;
import dev.elifian.journal.common.map.MapServer;
import dev.elifian.journal.common.marker.MarkerService;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.network.c2s.AlbumAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.AlbumRemoveC2SPacket;
import dev.elifian.journal.common.network.c2s.AlbumWriteC2SPacket;
import dev.elifian.journal.common.network.c2s.BestiaryAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.BestiaryDetachC2SPacket;
import dev.elifian.journal.common.network.c2s.BiomeRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.BiomeSearchC2SPacket;
import dev.elifian.journal.common.network.c2s.ConfigEditC2SPacket;
import dev.elifian.journal.common.network.c2s.FindAttachC2SPacket;
import dev.elifian.journal.common.network.c2s.FindDetachC2SPacket;
import dev.elifian.journal.common.network.c2s.JournalReadingC2SPacket;
import dev.elifian.journal.common.network.c2s.MarkerRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.PinMarkerC2SPacket;
import dev.elifian.journal.common.network.c2s.RegionRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.ScrapPasteC2SPacket;
import dev.elifian.journal.common.network.c2s.ScrapRequestC2SPacket;
import dev.elifian.journal.common.network.c2s.ScrapTearC2SPacket;
import dev.elifian.journal.common.network.c2s.StrokeRequestC2SPacket;
import dev.elifian.journal.common.network.s2c.AlbumLimitsS2CPacket;
import dev.elifian.journal.common.network.s2c.BestiaryDataS2CPacket;
import dev.elifian.journal.common.network.s2c.BestiaryProgressS2CPacket;
import dev.elifian.journal.common.network.s2c.BiomeAnswerS2CPacket;
import dev.elifian.journal.common.network.s2c.BiomeFoundS2CPacket;
import dev.elifian.journal.common.network.s2c.ChunkUpdateS2CPacket;
import dev.elifian.journal.common.network.s2c.ConfigSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.FindDataS2CPacket;
import dev.elifian.journal.common.network.s2c.FindProgressS2CPacket;
import dev.elifian.journal.common.network.s2c.FindSightS2CPacket;
import dev.elifian.journal.common.network.s2c.JournalDataS2CPacket;
import dev.elifian.journal.common.network.s2c.JournalReadingSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.MapResetS2CPacket;
import dev.elifian.journal.common.network.s2c.MarkerSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.ModulesSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.NoticeS2CPacket;
import dev.elifian.journal.common.network.s2c.PaletteSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.PinSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.RegionSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.RumorSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.ScrapDataS2CPacket;
import dev.elifian.journal.common.network.s2c.ScrapSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.StrokeStylesS2CPacket;
import dev.elifian.journal.common.network.s2c.StrokeSyncS2CPacket;
import dev.elifian.journal.common.network.s2c.TeammateSyncS2CPacket;
import dev.elifian.journal.common.platform.Services;
import dev.elifian.journal.common.scrap.ScrapService;
import dev.elifian.journal.common.stroke.StrokeService;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class NetworkProtocol {

    public static final String VERSION = "14";

    private NetworkProtocol() {
    }

    public static Component missingText() {
        return Component.translatableWithFallback("disconnect.wanderers_journal.missing", "This server needs Wanderer's Journal, network protocol %s", VERSION);
    }

    public static void register(Registrar registrar) {
        registrar.s2c(PaletteSyncS2CPacket.TYPE, PaletteSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(RegionSyncS2CPacket.TYPE, RegionSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(ChunkUpdateS2CPacket.TYPE, ChunkUpdateS2CPacket.STREAM_CODEC);
        registrar.s2c(MapResetS2CPacket.TYPE, MapResetS2CPacket.STREAM_CODEC);
        registrar.s2c(ModulesSyncS2CPacket.TYPE, ModulesSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(BiomeAnswerS2CPacket.TYPE, BiomeAnswerS2CPacket.STREAM_CODEC);
        registrar.s2c(BiomeFoundS2CPacket.TYPE, BiomeFoundS2CPacket.STREAM_CODEC);
        registrar.s2c(BestiaryDataS2CPacket.TYPE, BestiaryDataS2CPacket.STREAM_CODEC);
        registrar.s2c(BestiaryProgressS2CPacket.TYPE, BestiaryProgressS2CPacket.STREAM_CODEC);
        registrar.s2c(FindDataS2CPacket.TYPE, FindDataS2CPacket.STREAM_CODEC);
        registrar.s2c(FindProgressS2CPacket.TYPE, FindProgressS2CPacket.STREAM_CODEC);
        registrar.s2c(FindSightS2CPacket.TYPE, FindSightS2CPacket.STREAM_CODEC);
        registrar.s2c(MarkerSyncS2CPacket.TYPE, MarkerSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(PinSyncS2CPacket.TYPE, PinSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(TeammateSyncS2CPacket.TYPE, TeammateSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(StrokeSyncS2CPacket.TYPE, StrokeSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(StrokeStylesS2CPacket.TYPE, StrokeStylesS2CPacket.STREAM_CODEC);
        registrar.s2c(ScrapSyncS2CPacket.TYPE, ScrapSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(ScrapDataS2CPacket.TYPE, ScrapDataS2CPacket.STREAM_CODEC);
        registrar.s2c(RumorSyncS2CPacket.TYPE, RumorSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(JournalReadingSyncS2CPacket.TYPE, JournalReadingSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(ConfigSyncS2CPacket.TYPE, ConfigSyncS2CPacket.STREAM_CODEC);
        registrar.s2c(NoticeS2CPacket.TYPE, NoticeS2CPacket.STREAM_CODEC);
        registrar.s2c(JournalDataS2CPacket.TYPE, JournalDataS2CPacket.STREAM_CODEC);
        registrar.s2c(AlbumLimitsS2CPacket.TYPE, AlbumLimitsS2CPacket.STREAM_CODEC);

        registrar.c2s(RegionRequestC2SPacket.TYPE, RegionRequestC2SPacket.STREAM_CODEC, MapServer::request);
        registrar.c2s(BiomeRequestC2SPacket.TYPE, BiomeRequestC2SPacket.STREAM_CODEC, MapServer::request);
        registrar.c2s(BiomeSearchC2SPacket.TYPE, BiomeSearchC2SPacket.STREAM_CODEC, gated(JournalModule.BESTIARY, MapServer::search));
        registrar.c2s(BestiaryAttachC2SPacket.TYPE, BestiaryAttachC2SPacket.STREAM_CODEC, gated(JournalModule.BESTIARY, BestiaryService::attach));
        registrar.c2s(BestiaryDetachC2SPacket.TYPE, BestiaryDetachC2SPacket.STREAM_CODEC, gated(JournalModule.BESTIARY, BestiaryService::detach));
        registrar.c2s(FindAttachC2SPacket.TYPE, FindAttachC2SPacket.STREAM_CODEC, gated(JournalModule.FINDS, FindService::attach));
        registrar.c2s(FindDetachC2SPacket.TYPE, FindDetachC2SPacket.STREAM_CODEC, gated(JournalModule.FINDS, FindService::detach));
        registrar.c2s(AlbumWriteC2SPacket.TYPE, AlbumWriteC2SPacket.STREAM_CODEC, gated(JournalModule.ALBUM, AlbumService::write));
        registrar.c2s(AlbumAttachC2SPacket.TYPE, AlbumAttachC2SPacket.STREAM_CODEC, gated(JournalModule.ALBUM, AlbumService::attach));
        registrar.c2s(AlbumRemoveC2SPacket.TYPE, AlbumRemoveC2SPacket.STREAM_CODEC, gated(JournalModule.ALBUM, AlbumService::remove));
        registrar.c2s(MarkerRequestC2SPacket.TYPE, MarkerRequestC2SPacket.STREAM_CODEC, gated(JournalModule.MARKERS, MarkerService::handle));
        registrar.c2s(PinMarkerC2SPacket.TYPE, PinMarkerC2SPacket.STREAM_CODEC, gated(JournalModule.MARKERS, MarkerService::handlePin));
        registrar.c2s(JournalReadingC2SPacket.TYPE, JournalReadingC2SPacket.STREAM_CODEC, JournalReadings::handle);
        registrar.c2s(StrokeRequestC2SPacket.TYPE, StrokeRequestC2SPacket.STREAM_CODEC, gated(JournalModule.DRAWING, StrokeService::handle));
        registrar.c2s(ScrapTearC2SPacket.TYPE, ScrapTearC2SPacket.STREAM_CODEC, gated(JournalModule.SCRAPS, ScrapService::tear));
        registrar.c2s(ScrapRequestC2SPacket.TYPE, ScrapRequestC2SPacket.STREAM_CODEC, gated(JournalModule.SCRAPS, ScrapService::request));
        registrar.c2s(ScrapPasteC2SPacket.TYPE, ScrapPasteC2SPacket.STREAM_CODEC, ScrapService::handlePaste);
        registrar.c2s(ConfigEditC2SPacket.TYPE, ConfigEditC2SPacket.STREAM_CODEC, SettingsService::handle);
    }

    /** Sends without a channel check; callers that may reach players without the mod use {@link #sendIfPresent} or check {@link #accepts} first. */
    public static void send(ServerPlayer player, CustomPacketPayload payload) {
        player.connection.send(new ClientboundCustomPayloadPacket(payload));
    }

    public static boolean accepts(ServerPlayer player, CustomPacketPayload.Type<?> type) {
        return Services.PLATFORM.hasChannel(player, type);
    }

    /** Sends only when the player's client registered the payload; returns whether it was sent. */
    public static boolean sendIfPresent(ServerPlayer player, CustomPacketPayload payload) {
        if (!accepts(player, payload.type())) return false;
        send(player, payload);
        return true;
    }

    /** Sends to every player tracking {@code source}, and to {@code source}. */
    public static void broadcast(ServerPlayer source, CustomPacketPayload payload) {
        ((ServerLevel) source.level()).getChunkSource().broadcast(source, new ClientboundCustomPayloadPacket(payload));
    }

    private static <T extends CustomPacketPayload> BiConsumer<ServerPlayer, T> gated(JournalModule module, BiConsumer<ServerPlayer, T> handler) {
        return (player, payload) -> {
            if (JournalModules.enabled(module)) handler.accept(player, payload);
        };
    }

    /** Loader side of {@link #register}; c2s handlers must run on the server thread. */
    public interface Registrar {

        <T extends CustomPacketPayload> void s2c(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec);

        <T extends CustomPacketPayload> void c2s(CustomPacketPayload.Type<T> type, StreamCodec<? super RegistryFriendlyByteBuf, T> codec, BiConsumer<ServerPlayer, T> handler);
    }
}
