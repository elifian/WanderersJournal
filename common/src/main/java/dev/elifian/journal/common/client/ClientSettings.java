package dev.elifian.journal.common.client;

import dev.elifian.journal.common.client.bestiary.BestiarySort;
import dev.elifian.journal.common.client.catalog.ChapterStyle;
import dev.elifian.journal.common.client.find.FindSort;
import dev.elifian.journal.common.client.gui.ButtonStyle;
import dev.elifian.journal.common.client.gui.CompassWidget;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalGui;
import dev.elifian.journal.common.client.gui.JournalTooltip;
import dev.elifian.journal.common.client.gui.JournalTypeface;
import dev.elifian.journal.common.client.gui.Typefaces;
import dev.elifian.journal.common.client.hotkey.Hotkeys;
import dev.elifian.journal.common.client.hud.MinimapCorner;
import dev.elifian.journal.common.client.map.MapSettings;
import dev.elifian.journal.common.client.map.ParchmentSettings;
import dev.elifian.journal.common.client.marker.MarkerClientSettings;
import dev.elifian.journal.common.client.rumor.RumorClientSettings;
import dev.elifian.journal.common.client.scrap.ScrapClientSettings;
import dev.elifian.journal.common.config.ChoiceSetting;
import dev.elifian.journal.common.config.ColorListSetting;
import dev.elifian.journal.common.config.ConfigFile;
import dev.elifian.journal.common.config.DecimalSetting;
import dev.elifian.journal.common.config.IdChoiceSetting;
import dev.elifian.journal.common.config.IdListSetting;
import dev.elifian.journal.common.config.SettingGroup;
import dev.elifian.journal.common.config.Toggle;
import dev.elifian.journal.common.config.Unit;
import dev.elifian.journal.common.config.WholeSetting;
import dev.elifian.journal.common.module.JournalModule;
import dev.elifian.journal.common.module.ModuleToggles;
import java.util.stream.Stream;

public final class ClientSettings {

    private static final ModuleToggles MODULES = new ModuleToggles(JournalModule::clientDefault, "Journal features. A feature turned off here is hidden for you only; the server may turn one off for everyone.", "off hides it for you only");

    private static final ChoiceSetting<ClientOnlyMode> CLIENT_ONLY_MODE = new ChoiceSetting<>("clientOnlyMode", ClientOnlyMode.AUTO, "On a server without the mod: \"auto\" keeps the map, markers and lines on this computer, \"off\" turns the journal off there");

    private static final DecimalSetting ZOOM_STEP = new DecimalSetting("zoomStep", 1.15, 1.01, 2.0, 0.01, Unit.NONE, "Zoom factor of one mouse wheel notch");
    private static final DecimalSetting MIN_SCALE = new DecimalSetting("minScale", 0.0625, 0.01, 1.0, 0.01, Unit.NONE, "Smallest map scale in screen pixels per block");
    private static final DecimalSetting MIN_CHUNK_PIXELS = new DecimalSetting("minChunkPixels", 4.0, 1.0, 32.0, 1.0, Unit.PIXELS, "Smallest size of a chunk on screen, in pixels, before neighbouring chunks merge into one coarser tile");
    private static final DecimalSetting MAX_SCALE = new DecimalSetting("maxScale", 8.0, 1.0, 64.0, 1.0, Unit.NONE, "Largest map scale in screen pixels per block");
    private static final DecimalSetting DEFAULT_SCALE = new DecimalSetting("defaultScale", 1.0, 0.01, 64.0, 0.25, Unit.NONE, "Map scale of a newly opened journal in screen pixels per block");
    private static final WholeSetting REGION_CACHE_LIMIT = new WholeSetting("regionCacheLimit", 4096, 16, 16384, 256, Unit.NONE, "Map regions of 32 by 32 chunks kept in memory per dimension; the regions around the player are never dropped");
    private static final WholeSetting PAN_STEP = new WholeSetting("panStep", 32, 4, 512, 4, Unit.PIXELS, "Screen pixels the map moves for one press of a pan key");
    private static final DecimalSetting HEARSAY_FADE = new DecimalSetting("hearsayFade", 0.5, 0.0, 1.0, 0.05, Unit.NONE, "How faded places known by hearsay are drawn on the map and the minimap; 0 draws them like explored ones");
    private static final WholeSetting EXPORT_MAX_SIZE = new WholeSetting("exportMaxSize", 4096, 512, 16384, 512, Unit.PIXELS, "Largest side in pixels of a saved map picture; it is written in strips of about 16 MB, so the size does not change the memory it takes");
    private static final DecimalSetting EXPORT_FRAME_TIME = new DecimalSetting("exportFrameTime", 0.002, 0.001, 0.05, 0.001, Unit.SECONDS, "Seconds a frame spends drawing a saved map picture; more saves faster and stutters more").formerly("exportFrameMillis", 1000.0);

    private static final Toggle MINIMAP_SHOWN = new Toggle("shown", true, "Shows the minimap; the minimap key switches it");
    private static final Toggle MINIMAP_REQUIRES_JOURNAL = new Toggle("requiresJournal", true, "Shows the minimap only while a journal is in the inventory");
    private static final Toggle MINIMAP_BIOME_NAME = new Toggle("biomeName", true, "Shows the name of a biome the player enters next to the minimap");
    private static final ChoiceSetting<MinimapCorner> MINIMAP_CORNER = new ChoiceSetting<>("corner", MinimapCorner.TOP_RIGHT, "Screen corner the minimap is anchored to");
    private static final DecimalSetting MINIMAP_WIDTH = new DecimalSetting("widthPercent", 32.6, MapSettings.MIN_MINIMAP_WIDTH_PERCENT, MapSettings.MAX_MINIMAP_WIDTH_PERCENT, 0.1, Unit.PERCENT, "Width in percent of the GUI height");
    private static final DecimalSetting MINIMAP_HEIGHT = new DecimalSetting("heightPercent", 20.7, MapSettings.MIN_MINIMAP_HEIGHT_PERCENT, MapSettings.MAX_MINIMAP_HEIGHT_PERCENT, 0.1, Unit.PERCENT, "Height in percent of the GUI height");
    private static final DecimalSetting MINIMAP_OFFSET_X = new DecimalSetting("offsetXPercent", 0.75, 0.0, 100.0, 0.05, Unit.PERCENT, "Distance to the side edge of the screen in percent of the GUI height");
    private static final DecimalSetting MINIMAP_OFFSET_Y = new DecimalSetting("offsetYPercent", 0.75, 0.0, 100.0, 0.05, Unit.PERCENT, "Distance to the top or bottom edge of the screen in percent of the GUI height");

    private static final DecimalSetting TEAMMATE_SCALE = new DecimalSetting("iconScale", 1.0, 0.25, 4.0, 0.25, Unit.NONE, "Size multiplier of teammate icons");
    private static final DecimalSetting TEAMMATE_NAME_SCALE = new DecimalSetting("nameScale", 0.75, 0.0, 2.0, 0.25, Unit.NONE, "Size multiplier of teammate names; 0 hides names");

    private static final Toggle ALWAYS_SHOW_NAMES = new Toggle("alwaysShowNames", false, "Draws the name of every marker under its icon on the journal map");

    private static final Toggle LOCATOR_BAR = new Toggle("markers", true, "Draws markers on the locator bar when that mod is installed");
    private static final DecimalSetting LOCATOR_RANGE = new DecimalSetting("range", 1000.0, 16.0, 100000.0, 16.0, Unit.BLOCKS, "Greatest distance in blocks at which a marker is drawn on the locator bar");

    private static final WholeSetting TARGET_ARRIVE_DISTANCE = new WholeSetting("arriveDistance", 8, 1, 256, 1, Unit.BLOCKS, "Blocks from the marker at which you have arrived and the journal stops leading you there");
    private static final Toggle TARGET_DISTANCE = new Toggle("showDistance", true, "Writes the distance to the marker by the compass needle and the minimap arrow");

    private static final Toggle COMPASS_HIDE_OVER_SECTIONS = new Toggle("hideOverSections", true, "Leaves the compass out of journal sections whose buttons it would cover: the bestiary, finds, album and sections of other mods that ask for it");

    public static final ChoiceSetting<BestiarySort> BESTIARY_SORT = new ChoiceSetting<>("sort", BestiarySort.NAME, "Order of studied creatures: \"name\", \"newest\" first or most \"danger\" first; the journal switches it");
    public static final Toggle BESTIARY_HIDE_UNKNOWN = new Toggle("hideUnknown", false, "Leaves creatures not studied yet out of the contents; the journal switches it");
    public static final ChoiceSetting<FindSort> FINDS_SORT = new ChoiceSetting<>("sort", FindSort.NAME, "Order of found sights: \"name\" or \"newest\" first; the journal switches it");
    public static final Toggle FINDS_SPYGLASS_FOCUS = new Toggle("spyglassFocus", true, "Zooms a little further in while a spyglass rests on something that can still be found");
    public static final Toggle FINDS_SPYGLASS_NAME = new Toggle("spyglassName", true, "Writes the name of a find on a note in the spyglass while the find is being recorded");
    public static final Toggle FINDS_HIDE_UNKNOWN = new Toggle("hideUnknown", false, "Leaves finds not found yet out of the contents; the journal switches it");

    public static final ChoiceSetting<ChapterStyle> CHAPTER_STYLE = new ChoiceSetting<>("style", ChapterStyle.HATCH, "How the chapters of the bestiary and finds pages are told apart: \"hatch\" fills them with patterns, \"vivid_hatch\" with the same patterns in bright colours, \"color\" with plain colours");
    public static final ColorListSetting CHAPTER_COLORS = new ColorListSetting("colors", "Colours of the chapters in the \"color\" style, as #RRGGBB codes separated by commas; chapter after chapter takes the next one and starts over after the last", "#8B3A3A", "#4E7A45", "#3F5F8A", "#B08A2E", "#7A4E8A", "#3F7F7F");
    public static final IdListSetting CHAPTER_HATCHES = new IdListSetting("hatches", "Hatch textures of the chapters in the \"hatch\" style, 32 by 16 pixel images such as \"wanderers_journal:textures/gui/journal/hatch/nether/embers.png\"; chapter after chapter takes the next one and starts over after the last. Empty takes the hatches of the dimension you are in from wanderers_journal/hatches in resource packs");
    public static final WholeSetting CHAPTER_BAR_HEIGHT = new WholeSetting("barHeight", 12, 6, 24, 1, Unit.PIXELS, "Height in pixels of the chapter bar of the bestiary and finds pages");

    public static final Toggle INKED_DANGER = new Toggle("danger", false, "Danger skulls");
    public static final Toggle INKED_HEALTH = new Toggle("health", false, "Health heart");
    public static final Toggle INKED_ATTACK = new Toggle("attack", false, "Attack icon");
    public static final Toggle INKED_DROPS = new Toggle("drops", false, "Drop items");

    private static final ColorListSetting SCRAP_SELECTION_COLOR = new ColorListSetting("selectionColor", "Colour of the scissors selection as a #RRGGBB code; of a list only the first counts", "#8B3A3A");
    private static final ColorListSetting SCRAP_BLOCKED_COLOR = new ColorListSetting("blockedColor", "Colour of a scissors selection that overlaps chunks torn out before and not explored again, as a #RRGGBB code", "#C0392B");
    private static final DecimalSetting SCRAP_SELECTION_FILL = new DecimalSetting("selectionFill", 0.15, 0.0, 1.0, 0.05, Unit.NONE, "Opacity of the selection colour inside the scissors selection");
    private static final Toggle SCRAP_SNAP_TO_CHUNKS = new Toggle("snapToChunks", true, "Snaps the scissors selection to whole chunks; off snaps it to blocks");
    private static final DecimalSetting SCRAP_TORN_OPACITY = new DecimalSetting("tornOpacity", 0.85, 0.0, 1.0, 0.05, Unit.NONE, "Opacity of the torn mark a scrap leaves on the journal map when the server marks torn places");
    private static final WholeSetting SCRAP_PICTURE_SIZE = new WholeSetting("pictureSize", 1024, 64, 4096, 64, Unit.PIXELS, "Pixels of the longest side of a scrap picture in an item frame");
    private static final WholeSetting SCRAP_PICTURE_CACHE = new WholeSetting("pictureCache", 32, 4, 1024, 1, Unit.NONE, "Scrap pictures kept drawn at once; more hanging in sight are drawn again and again");
    private static final DecimalSetting SCRAP_FRAME_SIZE = new DecimalSetting("frameSize", 0.75, 0.25, 1.0, 0.05, Unit.NONE, "Share of an item frame side covered by the longest side of a scrap");
    private static final Toggle SCRAP_JOIN_FRAMES = new Toggle("joinFrames", true, "Spreads one scrap hung in neighbouring frames on a wall over them as a poster, and joins framed scraps of one size side by side into one map, each placed by where its area lies");
    private static final WholeSetting SCRAP_JOIN_GAP = new WholeSetting("joinGap", 1, 0, 4, 1, Unit.BLOCKS, "Empty wall blocks allowed between two framed scraps that still join");

    private static final Toggle RUMOR_CIRCLE = new Toggle("showCircle", true, "Draws the dashed circle around a rumoured place; off leaves only its question mark");

    private static final Toggle PARCHMENT_SHOWN = new Toggle("shown", true, "Decorates the unexplored paper of the map and the minimap; the decorations never reveal anything the map does not show");
    private static final Toggle PARCHMENT_BLEED = new Toggle("bleed", true, "Ink of explored chunks bleeds a little into the paper around them");
    private static final Toggle PARCHMENT_WEAR = new Toggle("wear", true, "Stains, scuffs and fold creases on the unexplored paper");
    private static final Toggle PARCHMENT_BACKDROP = new Toggle("backdrop", true, "Sparse motifs of each dimension on the unexplored paper, such as waves in the Overworld and stars in the End");
    private static final DecimalSetting PARCHMENT_BACKDROP_DENSITY = new DecimalSetting("backdropDensity", 0.5, 0.0, 1.0, 0.05, Unit.NONE, "How often motifs appear, from 0 to 1");
    private static final Toggle PARCHMENT_NOTES = new Toggle("notes", true, "Short handwritten notes on the unexplored paper, in the game language");
    private static final DecimalSetting PARCHMENT_NOTES_DENSITY = new DecimalSetting("notesDensity", 0.5, 0.0, 1.0, 0.05, Unit.NONE, "How often notes appear, from 0 to 1");
    private static final DecimalSetting PARCHMENT_NOTES_BIOME_CHANCE = new DecimalSetting("notesBiomeChance", 0.25, 0.0, 1.0, 0.05, Unit.NONE, "Share of notes near explored land that speak of the biome of the nearest explored chunk, from 0 to 1; 0 turns biome notes off");
    private static final Toggle PARCHMENT_NOTES_EVENTS = new Toggle("notesEvents", true, "Notes near a death marker, a rumour circle or a structure on the map speak of it");
    private static final DecimalSetting PARCHMENT_MIN_CELL_PIXELS = new DecimalSetting("minCellPixels", 4.0, 0.0, 64.0, 1.0, Unit.PIXELS, "Smallest size of a map cell on screen, in pixels, at which the decorations still show");

    private static final WholeSetting HOVER_LIFT = new WholeSetting("hoverLift", 10, 0, 50, 1, Unit.PERCENT, "Percent a button grows under the pointer; 0 turns the pop off");
    private static final DecimalSetting HOVER_RISE = new DecimalSetting("hoverRise", 0.16, 0.001, 2.0, 0.01, Unit.SECONDS, "Seconds a button takes to pop up under the pointer").formerly("hoverRiseMillis", 1000.0);
    private static final DecimalSetting HOVER_FALL = new DecimalSetting("hoverFall", 0.22, 0.001, 2.0, 0.01, Unit.SECONDS, "Seconds a button takes to settle back after the pointer leaves").formerly("hoverFallMillis", 1000.0);
    private static final WholeSetting PRESS_SQUISH = new WholeSetting("pressSquish", 35, 0, 90, 5, Unit.PERCENT, "Percent a pressed button is squashed; 0 turns the squash off");
    private static final DecimalSetting PRESS_TIME = new DecimalSetting("pressTime", 0.2, 0.001, 2.0, 0.01, Unit.SECONDS, "Seconds a pressed button takes to spring back").formerly("pressMillis", 1000.0);
    private static final WholeSetting TOOLTIP_SIZE = new WholeSetting("tooltipSize", 100, 50, 200, 10, Unit.PERCENT, "Size of every journal tooltip; 100 makes a letter pixel one 480th of the window height, so tooltips grow with the screen");
    private static final DecimalSetting TAB_PULL = new DecimalSetting("tabPull", 0.18, 0.001, 2.0, 0.01, Unit.SECONDS, "Seconds a note tab takes to slide out or back in").formerly("tabPullMillis", 1000.0);
    private static final IdChoiceSetting FONT = new IdChoiceSetting("font", JournalTypeface.PIXEL.id(), "Lettering of the journal's own text, tooltips, toasts and map labels: \"wanderers_journal:pixel\" hand-drawn pixel letters, \"wanderers_journal:script\" the handwriting of the map notes, \"wanderers_journal:vanilla\" the game font, or a typeface from a resource pack; vanilla screens, item tooltips outside the journal and chat keep their font", Typefaces::ids,
            id -> Typefaces.get(id).title());

    public static final ConfigFile FILE = new ConfigFile("client.json5", "Wanderer's Journal client settings. Changes apply without a restart.", ClientSettings::apply, Stream.concat(Stream.of(MODULES.group(), new SettingGroup("general", "How the journal behaves on servers.", CLIENT_ONLY_MODE), new SettingGroup("map", "The journal map.", ZOOM_STEP, MIN_SCALE, MIN_CHUNK_PIXELS, MAX_SCALE, DEFAULT_SCALE, REGION_CACHE_LIMIT, PAN_STEP, HEARSAY_FADE, EXPORT_MAX_SIZE, EXPORT_FRAME_TIME), new SettingGroup("minimap", "The minimap on the screen; drag it with the chat open.", MINIMAP_SHOWN, MINIMAP_REQUIRES_JOURNAL, MINIMAP_BIOME_NAME, MINIMAP_CORNER, MINIMAP_WIDTH, MINIMAP_HEIGHT, MINIMAP_OFFSET_X, MINIMAP_OFFSET_Y), new SettingGroup("teammates", "Teammates on the map.", TEAMMATE_SCALE, TEAMMATE_NAME_SCALE), new SettingGroup("markers", "Markers on the journal map.", ALWAYS_SHOW_NAMES), new SettingGroup("locatorBar", "Markers on the locator bar.", LOCATOR_BAR, LOCATOR_RANGE), new SettingGroup("target", "The marker the journal compass and the minimap lead you to.", TARGET_ARRIVE_DISTANCE, TARGET_DISTANCE), new SettingGroup("compass", "The compass attached to the journal.", COMPASS_HIDE_OVER_SECTIONS), new SettingGroup("bestiary", "The bestiary contents.", BESTIARY_SORT, BESTIARY_HIDE_UNKNOWN), new SettingGroup("bestiaryInk", "Bestiary icons drawn in journal ink instead of their own colours.", INKED_DANGER, INKED_HEALTH, INKED_ATTACK, INKED_DROPS), new SettingGroup("finds", "The finds contents.", FINDS_SORT, FINDS_HIDE_UNKNOWN, FINDS_SPYGLASS_FOCUS, FINDS_SPYGLASS_NAME), new SettingGroup("chapters", "The chapter bar on the bestiary and finds pages; click a segment to open its chapter.", CHAPTER_STYLE, CHAPTER_COLORS, CHAPTER_HATCHES, CHAPTER_BAR_HEIGHT), new SettingGroup("scraps", "Scraps torn out of the journal map with the scissors and hung in item frames.", SCRAP_SELECTION_COLOR, SCRAP_BLOCKED_COLOR, SCRAP_SELECTION_FILL, SCRAP_SNAP_TO_CHUNKS, SCRAP_TORN_OPACITY, SCRAP_PICTURE_SIZE, SCRAP_PICTURE_CACHE, SCRAP_FRAME_SIZE, SCRAP_JOIN_FRAMES, SCRAP_JOIN_GAP), new SettingGroup("rumors", "Rumours on the journal map and the minimap.", RUMOR_CIRCLE), new SettingGroup("parchment", "Decorations of the unexplored paper on the journal map and the minimap.", PARCHMENT_SHOWN, PARCHMENT_BLEED, PARCHMENT_WEAR, PARCHMENT_BACKDROP, PARCHMENT_BACKDROP_DENSITY, PARCHMENT_NOTES, PARCHMENT_NOTES_DENSITY, PARCHMENT_NOTES_BIOME_CHANCE, PARCHMENT_NOTES_EVENTS, PARCHMENT_MIN_CELL_PIXELS), new SettingGroup("interface", "Buttons and lettering of the journal.", HOVER_LIFT, HOVER_RISE, HOVER_FALL, PRESS_SQUISH, PRESS_TIME, TAB_PULL, TOOLTIP_SIZE, FONT)), Hotkeys.groups().stream()).toList());

    private static int revision;

    private ClientSettings() {
    }

    public static void toggleMinimap() {
        if (!ClientModules.enabled(JournalModule.MINIMAP)) return;
        MINIMAP_SHOWN.set(!MINIMAP_SHOWN.on());
        apply();
        FILE.save();
    }

    public static void saveMinimap() {
        MINIMAP_CORNER.set(MapSettings.minimapCorner);
        MINIMAP_WIDTH.set(MapSettings.minimapWidthPercent);
        MINIMAP_HEIGHT.set(MapSettings.minimapHeightPercent);
        MINIMAP_OFFSET_X.set(MapSettings.minimapOffsetXPercent);
        MINIMAP_OFFSET_Y.set(MapSettings.minimapOffsetYPercent);
        FILE.save();
    }

    /** Returns a counter that grows with every applied change of the client settings. */
    public static int revision() {
        return revision;
    }

    private static void apply() {
        revision++;
        ServerJournal.setClientOnlyMode(CLIENT_ONLY_MODE.get());
        ClientModules.choose(MODULES.enabled());
        MapSettings.zoomStep = ZOOM_STEP.value();
        MapSettings.minScale = MIN_SCALE.value();
        MapSettings.minChunkPixels = MIN_CHUNK_PIXELS.value();
        MapSettings.maxScale = Math.max(MIN_SCALE.value(), MAX_SCALE.value());
        MapSettings.defaultScale = DEFAULT_SCALE.value();
        MapSettings.regionCacheLimit = REGION_CACHE_LIMIT.value();
        MapSettings.hearsayFade = (float) HEARSAY_FADE.value();
        MapSettings.exportMaxSize = EXPORT_MAX_SIZE.value();
        MapSettings.exportFrameMillis = EXPORT_FRAME_TIME.millis();
        MapSettings.minimapShown = MINIMAP_SHOWN.on();
        MapSettings.minimapRequiresJournal = MINIMAP_REQUIRES_JOURNAL.on();
        MapSettings.minimapBiomeName = MINIMAP_BIOME_NAME.on();
        MapSettings.minimapCorner = MINIMAP_CORNER.get();
        MapSettings.minimapWidthPercent = MINIMAP_WIDTH.value();
        MapSettings.minimapHeightPercent = MINIMAP_HEIGHT.value();
        MapSettings.minimapOffsetXPercent = MINIMAP_OFFSET_X.value();
        MapSettings.minimapOffsetYPercent = MINIMAP_OFFSET_Y.value();
        MarkerClientSettings.teammateScale = TEAMMATE_SCALE.value();
        MarkerClientSettings.teammateNameScale = TEAMMATE_NAME_SCALE.value();
        MarkerClientSettings.alwaysShowNames = ALWAYS_SHOW_NAMES.on();
        MarkerClientSettings.locatorBar = LOCATOR_BAR.on();
        MarkerClientSettings.locatorRange = LOCATOR_RANGE.value();
        MarkerClientSettings.targetArriveDistance = TARGET_ARRIVE_DISTANCE.value();
        MarkerClientSettings.targetDistance = TARGET_DISTANCE.on();
        CompassWidget.hideOverSections = COMPASS_HIDE_OVER_SECTIONS.on();
        ScrapClientSettings.selectionColor = SCRAP_SELECTION_COLOR.get().getFirst();
        ScrapClientSettings.blockedColor = SCRAP_BLOCKED_COLOR.get().getFirst();
        ScrapClientSettings.selectionFill = (float) SCRAP_SELECTION_FILL.value();
        ScrapClientSettings.snapToChunks = SCRAP_SNAP_TO_CHUNKS.on();
        ScrapClientSettings.tornOpacity = (float) SCRAP_TORN_OPACITY.value();
        ScrapClientSettings.pictureSize = SCRAP_PICTURE_SIZE.value();
        ScrapClientSettings.pictureCache = SCRAP_PICTURE_CACHE.value();
        ScrapClientSettings.frameSize = (float) SCRAP_FRAME_SIZE.value();
        ScrapClientSettings.joinFrames = SCRAP_JOIN_FRAMES.on();
        ScrapClientSettings.joinGap = SCRAP_JOIN_GAP.value();
        RumorClientSettings.showCircle = RUMOR_CIRCLE.on();
        ParchmentSettings.shown = PARCHMENT_SHOWN.on();
        ParchmentSettings.bleed = PARCHMENT_BLEED.on();
        ParchmentSettings.wear = PARCHMENT_WEAR.on();
        ParchmentSettings.backdrop = PARCHMENT_BACKDROP.on();
        ParchmentSettings.backdropDensity = (float) PARCHMENT_BACKDROP_DENSITY.value();
        ParchmentSettings.notes = PARCHMENT_NOTES.on();
        ParchmentSettings.notesDensity = (float) PARCHMENT_NOTES_DENSITY.value();
        ParchmentSettings.notesBiomeChance = (float) PARCHMENT_NOTES_BIOME_CHANCE.value();
        ParchmentSettings.notesEvents = PARCHMENT_NOTES_EVENTS.on();
        ParchmentSettings.minCellPixels = PARCHMENT_MIN_CELL_PIXELS.value();
        MapSettings.panStep = PAN_STEP.value();
        JournalTooltip.setSize(TOOLTIP_SIZE.value() / 100.0f);
        JournalFonts.setTypeface(FONT.get());
        JournalGui.controls().setStyle(new ButtonStyle(HOVER_LIFT.value() / 100.0f, HOVER_RISE.fraction(), HOVER_FALL.fraction(), PRESS_SQUISH.value() / 100.0f, PRESS_TIME.fraction(), TAB_PULL.fraction()));
        Hotkeys.refresh();
    }
}
