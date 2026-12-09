package dev.elifian.journal.common.config;

import dev.elifian.journal.common.album.AlbumSettings;
import dev.elifian.journal.common.find.FindSettings;
import dev.elifian.journal.common.item.ink.InkMode;
import dev.elifian.journal.common.item.ink.InkSettings;
import dev.elifian.journal.common.map.KnowledgeMode;
import dev.elifian.journal.common.map.ServerMapSettings;
import dev.elifian.journal.common.map.SharingScope;
import dev.elifian.journal.common.map.SharingSettings;
import dev.elifian.journal.common.marker.MarkerInk;
import dev.elifian.journal.common.marker.MarkerSettings;
import dev.elifian.journal.common.marker.Visibility;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.JournalModules;
import dev.elifian.journal.common.module.ModuleToggles;
import dev.elifian.journal.common.rumor.RumorSettings;
import dev.elifian.journal.common.scrap.AfterTearing;
import dev.elifian.journal.common.scrap.ScrapArea;
import dev.elifian.journal.common.scrap.ScrapSettings;
import dev.elifian.journal.common.stroke.Stroke;
import dev.elifian.journal.common.stroke.StrokeSettings;

/**
 * Server declarations. Every settings holder, and every data holder rebuilt by a resource reload, publishes one immutable snapshot through a volatile field,
 * swapped whole when the config applies or the reload finishes; readers take one reference per operation and never see a mix of old and new values.
 */
public final class ServerSettings {

    private static final double SECONDS_PER_MINUTE = 60.0;
    private static final ModuleToggles MODULES = new ModuleToggles(JournalModule::serverDefault, "Journal features. A feature turned off here is off for every player; what was recorded with it is kept and comes back when it is on again.", "off turns it off for every player");

    private static final ChoiceSetting<KnowledgeMode> KNOWLEDGE = new ChoiceSetting<>("knowledge", KnowledgeMode.TEAM, "Who owns explored map: \"team\" shares it inside a team, \"player\" keeps it personal, \"server\" shares it with everyone, \"journal\" keeps it in the journal book itself, so whoever holds that book reads it");
    private static final Toggle MERGE_ON_JOIN = new Toggle("mergeOnJoin", true, "Add the personal map of a player to the team map when they join the team");
    private static final Toggle REQUIRE_JOURNAL = new Toggle("requireJournal", true, "Only players carrying a journal explore the map");
    private static final WholeSetting SCAN_RADIUS = new WholeSetting("scanRadius", 9, 1, 32, 1, Unit.NONE, "Radius in chunks around a player that is explored");
    private static final WholeSetting CHUNKS_PER_TICK = new WholeSetting("chunksPerTick", 4, 1, 64, 1, Unit.NONE, "Chunk scans per server tick, shared by all players");
    private static final DecimalSetting SCAN_INTERVAL = new DecimalSetting("scanInterval", 0.5, 0.05, 10.0, 0.05, Unit.SECONDS, "Seconds between exploration passes around one player").formerly("scanIntervalTicks", 20.0);
    private static final DecimalSetting RESCAN_INTERVAL = new DecimalSetting("rescanInterval", 600.0, 60.0, 86400.0, 60.0, Unit.SECONDS, "Seconds after which a revisited chunk is scanned again").formerly("rescanMinutes", 1.0 / 60.0);
    private static final WholeSetting HILL_RELIEF = new WholeSetting("hillRelief", 10, 1, 128, 1, Unit.BLOCKS, "Height difference inside a chunk that makes it hills");
    private static final WholeSetting PEAK_RELIEF = new WholeSetting("peakRelief", 32, 1, 256, 1, Unit.BLOCKS, "Height difference inside a chunk that makes it a peak");
    private static final WholeSetting REGIONS_PER_TICK = new WholeSetting("regionsPerTick", 2, 1, 16, 1, Unit.NONE, "Map regions sent to one player per tick when the journal asks for them");
    private static final DecimalSetting SAVE_INTERVAL = new DecimalSetting("saveInterval", 30.0, 5.0, 600.0, 5.0, Unit.SECONDS, "Seconds between map saves").formerly("saveIntervalSeconds", 1.0);
    private static final IdListSetting IGNORED_DIMENSIONS = new IdListSetting("ignoredDimensions", "Dimensions that are never explored");

    private static final ChoiceSetting<Visibility> DEFAULT_VISIBILITY = new ChoiceSetting<>("defaultVisibility", Visibility.PRIVATE, "Visibility a new marker starts with: \"private\", \"team\" or \"public\"");
    private static final WholeSetting MAX_PER_PLAYER = new WholeSetting("maxPerPlayer", 256, 1, 100000, 16, Unit.NONE, "Markers one player may place by hand");
    private static final WholeSetting MAX_GRAVES = new WholeSetting("maxGraves", 8, 1, 1000, 1, Unit.NONE, "Grave markers kept per player; the oldest is removed first");
    private static final WholeSetting BLOCK_LIMIT = new WholeSetting("blockLimit", 512, 0, 100000, 16, Unit.NONE, "Block markers one owner may have; the server counts as one owner, past the limit new ones are not created");
    private static final DecimalSetting BLOCK_CHECK_INTERVAL = new DecimalSetting("blockCheckInterval", 5.0, 0.0, 3600.0, 1.0, Unit.SECONDS, "Seconds between checks of up to 64 block markers in loaded chunks, round-robin: markers whose block or rule is gone are removed and labels follow their rule; 0 turns the checks off").formerly("blockCheckTicks", 20.0);
    private static final WholeSetting INK_TO_CREATE = new WholeSetting("inkToCreate", 16, 0, 100000, 1, Unit.BLOCKS, "Blocks of line worth of ink a player spends from the journal to place a marker by hand, of the dye nearest its colour or prismatic ink; 0 or free drawing ink makes it free");
    private static final WholeSetting INK_TO_RECOLOR = new WholeSetting("inkToRecolor", 8, 0, 100000, 1, Unit.BLOCKS, "Blocks of line worth of ink a player spends to give a marker a new colour; taking the colour away is free, 0 or free drawing ink makes it free");

    private static final DecimalSetting TEAMMATE_INTERVAL = new DecimalSetting("interval", 0.5, 0.05, 60.0, 0.05, Unit.SECONDS, "Seconds between teammate position updates").formerly("intervalTicks", 20.0);

    private static final ChoiceSetting<SharingScope> SHARING_SCOPE = new ChoiceSetting<>("scope", SharingScope.TEAM, "Whose maps a player hears of: \"team\" teammates and whoever other mods allow, \"everyone\" every player of the server");
    private static final WholeSetting HEARSAY_RADIUS = new WholeSetting("radius", 0, 0, 4096, 1, Unit.NONE, "Chunks around a player within which places heard of are shown; 0 shows them everywhere");
    private static final WholeSetting HEARSAY_MAX_MAPS = new WholeSetting("maxMaps", 32, 1, 1024, 1, Unit.NONE, "Most maps of other players one player hears of");
    private static final DecimalSetting HEARSAY_REFRESH = new DecimalSetting("refresh", 30.0, 5.0, 600.0, 5.0, Unit.SECONDS, "Seconds between checks of who shares maps with whom; a change shows as the client refreshes the regions it draws").formerly("refreshSeconds", 1.0);

    private static final DecimalSetting FIND_SCAN_TIME = new DecimalSetting("scanTime", 2.0, 0.05, 60.0, 0.05, Unit.SECONDS, "Seconds a block has to stay in a spyglass view to be recorded").formerly("scanTicks", 20.0);

    private static final WholeSetting ALBUM_MAX_ENTRIES = new WholeSetting("maxEntries", AlbumSettings.DEFAULT_ENTRIES, 1, 512, 16, Unit.NONE, "Pages one album may have; with journal knowledge the album belongs to the journal book");
    private static final WholeSetting ALBUM_MAX_TEXT = new WholeSetting("maxText", AlbumSettings.DEFAULT_TEXT, 16, 512, 16, Unit.NONE, "Characters of text one album page may hold");

    private static final WholeSetting MAX_STROKES_PER_PLAYER = new WholeSetting("maxStrokesPerPlayer", 128, 1, 100000, 8, Unit.NONE, "Lines one player may keep on the map");
    private static final WholeSetting MAX_POINTS_PER_STROKE = new WholeSetting("maxPointsPerStroke", 512, 2, Stroke.MAX_POINTS, 16, Unit.NONE, "Points one line may have after it is smoothed");
    private static final ChoiceSetting<InkMode> INK = new ChoiceSetting<>("ink", InkMode.DYE, "What drawing costs: \"dye\" spends ink loaded into the journal, \"free\" draws without limit");
    private static final WholeSetting BLOCKS_PER_DYE = new WholeSetting("blocksPerDye", 256, 1, 100000, 16, Unit.BLOCKS, "Blocks of stroke length one dye adds to the journal");
    private static final WholeSetting MULTI_DYE_MULTIPLIER = new WholeSetting("multiDyeMultiplier", 8, 1, 1000, 1, Unit.NONE, "How many dyes of ink one prismatic ink bottle is worth");

    private static final WholeSetting SCRAP_MAX_SIZE = new WholeSetting("maxSize", 1024, 16, ScrapArea.MAX_SIDE, 16, Unit.BLOCKS, "Longest side of a scrap in blocks");
    private static final Toggle SCRAP_REQUIRE_JOURNAL = new Toggle("requireJournal", true, "Tearing a scrap needs a journal in the inventory");
    private static final ChoiceSetting<AfterTearing> AFTER_TEARING = new ChoiceSetting<>("afterTearing", AfterTearing.NONE, "What tearing leaves on the journal map: \"none\" keeps the map whole, \"mark\" tears the chunks out of the map of everyone who shares it until they are explored again");
    private static final DecimalSetting SCRAP_COOLDOWN = new DecimalSetting("cooldown", 1.0, 0.0, 600.0, 0.5, Unit.SECONDS, "Seconds a player waits between two scraps").formerly("cooldownTicks", 20.0);
    private static final WholeSetting SCRAP_MAX_TORN_CHUNKS = new WholeSetting("maxTornChunks", 65536, 1024, 262144, 1024, Unit.NONE, "Most torn chunks one map keeps marked with \"mark\"; past it the oldest tears heal at once");
    private static final Toggle SCRAP_PASTE_BACK = new Toggle("pasteBack", true, "Lets a player paste a scrap into a journal map by putting it on a journal in the inventory");

    private static final WholeSetting RUMOR_MAX_ACTIVE = new WholeSetting("maxActive", 8, 1, 256, 1, Unit.NONE, "Rumours one player may have at once, counting those whose place is still being looked for");
    private static final WholeSetting RUMOR_LOOKUP_RANGE = new WholeSetting("lookupRange", 10240, 256, 30000, 256, Unit.BLOCKS, "Greatest distance in blocks from the player at which the place of a rumour is looked for");
    private static final Toggle RUMOR_GENERATE_STARTS = new Toggle("generateStarts", true, "Lets a structure search generate one chunk per tick up to its structure starts, as /locate does; off reads only starts that chunks already have, so no tick runs long");
    private static final DecimalSetting RUMOR_LOOKUP_TIME = new DecimalSetting("lookupTimePerTick", 0.001, 0.001, 0.02, 0.001, Unit.SECONDS, "Seconds all rumour searches together may take in one server tick to confirm what the worker thread found; a rare place takes more ticks, never a longer tick").formerly("lookupMillisPerTick", 1000.0);

    private static final Toggle PRISMATIC_DYEING = new Toggle("prismaticDyeing", true, "Lets prismatic ink dye sheep, tamed wolves and cats, and coloured blocks");

    public static final ConfigFile FILE = new ConfigFile("server.json5", "Wanderer's Journal server settings. Changes apply while the server runs.", ServerSettings::apply, MODULES.group(), new SettingGroup("map", "Exploring the map.", KNOWLEDGE, MERGE_ON_JOIN, REQUIRE_JOURNAL, SCAN_RADIUS, CHUNKS_PER_TICK, SCAN_INTERVAL, RESCAN_INTERVAL, HILL_RELIEF, PEAK_RELIEF, REGIONS_PER_TICK, SAVE_INTERVAL, IGNORED_DIMENSIONS), new SettingGroup("markers", "Markers placed by players, graves and block markers.", DEFAULT_VISIBILITY, MAX_PER_PLAYER, MAX_GRAVES, BLOCK_LIMIT, BLOCK_CHECK_INTERVAL, INK_TO_CREATE, INK_TO_RECOLOR), new SettingGroup("teammates", "Teammate positions on the map.", TEAMMATE_INTERVAL), new SettingGroup("sharing", "Places heard of from other players.", SHARING_SCOPE, HEARSAY_RADIUS, HEARSAY_MAX_MAPS, HEARSAY_REFRESH), new SettingGroup("finds", "Plants, structures and other sights recorded in the journal.", FIND_SCAN_TIME), new SettingGroup("album", "The album: pages with a photograph and notes kept in the journal.", ALBUM_MAX_ENTRIES, ALBUM_MAX_TEXT), new SettingGroup("drawing", "Drawing on the map.", MAX_STROKES_PER_PLAYER, MAX_POINTS_PER_STROKE, INK, BLOCKS_PER_DYE, MULTI_DYE_MULTIPLIER, PRISMATIC_DYEING), new SettingGroup("scraps", "Scraps torn out of the journal map.", SCRAP_MAX_SIZE, SCRAP_REQUIRE_JOURNAL, AFTER_TEARING, SCRAP_COOLDOWN, SCRAP_MAX_TORN_CHUNKS, SCRAP_PASTE_BACK), new SettingGroup("rumors", "Rumours: dashed circles on the map around a place a player heard of.", RUMOR_MAX_ACTIVE, RUMOR_LOOKUP_RANGE, RUMOR_LOOKUP_TIME, RUMOR_GENERATE_STARTS));

    private ServerSettings() {
    }

    public static boolean prismaticDyeing() {
        return PRISMATIC_DYEING.on();
    }

    private static void apply() {
        JournalModules.set(MODULES.enabled());
        ServerMapSettings.set(new ServerMapSettings(KNOWLEDGE.get(), MERGE_ON_JOIN.on(), REQUIRE_JOURNAL.on(), SCAN_RADIUS.value(), CHUNKS_PER_TICK.value(), SCAN_INTERVAL.ticks(), (int) Math.round(RESCAN_INTERVAL.value() / SECONDS_PER_MINUTE), HILL_RELIEF.value(), PEAK_RELIEF.value(), REGIONS_PER_TICK.value(), SAVE_INTERVAL.ticks(), IGNORED_DIMENSIONS.get()));
        MarkerSettings.set(new MarkerSettings(DEFAULT_VISIBILITY.get(), MAX_PER_PLAYER.value(), MAX_GRAVES.value(), TEAMMATE_INTERVAL.ticks(), BLOCK_LIMIT.value(), BLOCK_CHECK_INTERVAL.ticks(), new MarkerInk(INK_TO_CREATE.value(), INK_TO_RECOLOR.value())));
        SharingSettings.set(new SharingSettings(SHARING_SCOPE.get(), HEARSAY_RADIUS.value(), HEARSAY_MAX_MAPS.value(), HEARSAY_REFRESH.ticks()));
        FindSettings.set(new FindSettings(FIND_SCAN_TIME.ticks()));
        AlbumSettings.set(new AlbumSettings(ALBUM_MAX_ENTRIES.value(), ALBUM_MAX_TEXT.value()));
        InkSettings.set(new InkSettings(INK.get(), BLOCKS_PER_DYE.value(), MULTI_DYE_MULTIPLIER.value()));
        StrokeSettings.set(new StrokeSettings(MAX_STROKES_PER_PLAYER.value(), MAX_POINTS_PER_STROKE.value()));
        ScrapSettings.set(new ScrapSettings(SCRAP_MAX_SIZE.value(), SCRAP_REQUIRE_JOURNAL.on(), AFTER_TEARING.get(), SCRAP_COOLDOWN.ticks(), SCRAP_MAX_TORN_CHUNKS.value(), SCRAP_PASTE_BACK.on()));
        RumorSettings.set(new RumorSettings(RUMOR_MAX_ACTIVE.value(), RUMOR_LOOKUP_RANGE.value(), RUMOR_LOOKUP_TIME.millis(), RUMOR_GENERATE_STARTS.on()));
        SettingsService.changed();
    }
}
