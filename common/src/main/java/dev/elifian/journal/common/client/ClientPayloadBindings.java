package dev.elifian.journal.common.client;

import dev.elifian.journal.common.client.album.ClientAlbum;
import dev.elifian.journal.common.client.bestiary.ClientBestiary;
import dev.elifian.journal.common.client.find.ClientFinds;
import dev.elifian.journal.common.client.find.SpyglassFocus;
import dev.elifian.journal.common.client.config.ClientServerSettings;
import dev.elifian.journal.common.client.gui.JournalToast;
import dev.elifian.journal.common.client.gui.OpenJournal;
import dev.elifian.journal.common.client.map.BiomeHighlight;
import dev.elifian.journal.common.client.map.ClientMapCache;
import dev.elifian.journal.common.client.marker.ClientMarkers;
import dev.elifian.journal.common.client.marker.ClientTeammates;
import dev.elifian.journal.common.client.rumor.ClientRumors;
import dev.elifian.journal.common.client.scrap.ClientScraps;
import dev.elifian.journal.common.client.stroke.ClientStrokeStyles;
import dev.elifian.journal.common.client.stroke.ClientStrokes;
import dev.elifian.journal.common.network.ClientPayloads;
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

public final class ClientPayloadBindings {

    private ClientPayloadBindings() {
    }

    public static void install() {
        ClientPayloads.bind(PaletteSyncS2CPacket.TYPE, PaletteSyncS2CPacket.class, ClientMapCache::onPalette);
        ClientPayloads.bind(RegionSyncS2CPacket.TYPE, RegionSyncS2CPacket.class, ClientMapCache::onRegion);
        ClientPayloads.bind(ChunkUpdateS2CPacket.TYPE, ChunkUpdateS2CPacket.class, ClientMapCache::onChunks);
        ClientPayloads.bind(MapResetS2CPacket.TYPE, MapResetS2CPacket.class, ClientMapCache::onReset);
        ClientPayloads.bind(BiomeAnswerS2CPacket.TYPE, BiomeAnswerS2CPacket.class, ClientMapCache::onBiome);
        ClientPayloads.bind(ModulesSyncS2CPacket.TYPE, ModulesSyncS2CPacket.class, ClientModules::accept);
        ClientPayloads.bind(BiomeFoundS2CPacket.TYPE, BiomeFoundS2CPacket.class, BiomeHighlight::accept);
        ClientPayloads.bind(BestiaryDataS2CPacket.TYPE, BestiaryDataS2CPacket.class, ClientBestiary::accept);
        ClientPayloads.bind(BestiaryProgressS2CPacket.TYPE, BestiaryProgressS2CPacket.class, ClientBestiary::accept);
        ClientPayloads.bind(FindDataS2CPacket.TYPE, FindDataS2CPacket.class, ClientFinds::accept);
        ClientPayloads.bind(FindProgressS2CPacket.TYPE, FindProgressS2CPacket.class, ClientFinds::accept);
        ClientPayloads.bind(FindSightS2CPacket.TYPE, FindSightS2CPacket.class, SpyglassFocus::accept);
        ClientPayloads.bind(MarkerSyncS2CPacket.TYPE, MarkerSyncS2CPacket.class, ClientMarkers::accept);
        ClientPayloads.bind(PinSyncS2CPacket.TYPE, PinSyncS2CPacket.class, ClientMarkers::accept);
        ClientPayloads.bind(JournalReadingSyncS2CPacket.TYPE, JournalReadingSyncS2CPacket.class, OpenJournal::accept);
        ClientPayloads.bind(TeammateSyncS2CPacket.TYPE, TeammateSyncS2CPacket.class, ClientTeammates::accept);
        ClientPayloads.bind(StrokeSyncS2CPacket.TYPE, StrokeSyncS2CPacket.class, ClientStrokes::accept);
        ClientPayloads.bind(StrokeStylesS2CPacket.TYPE, StrokeStylesS2CPacket.class, ClientStrokeStyles::accept);
        ClientPayloads.bind(ScrapSyncS2CPacket.TYPE, ScrapSyncS2CPacket.class, ClientScraps::accept);
        ClientPayloads.bind(ScrapDataS2CPacket.TYPE, ScrapDataS2CPacket.class, ClientScraps::accept);
        ClientPayloads.bind(RumorSyncS2CPacket.TYPE, RumorSyncS2CPacket.class, ClientRumors::accept);
        ClientPayloads.bind(ConfigSyncS2CPacket.TYPE, ConfigSyncS2CPacket.class, ClientServerSettings::accept);
        ClientPayloads.bind(NoticeS2CPacket.TYPE, NoticeS2CPacket.class, JournalToast::accept);
        ClientPayloads.bind(JournalDataS2CPacket.TYPE, JournalDataS2CPacket.class, JournalDataS2CPacket::deliver);
        ClientPayloads.bind(AlbumLimitsS2CPacket.TYPE, AlbumLimitsS2CPacket.class, ClientAlbum::accept);
    }
}
