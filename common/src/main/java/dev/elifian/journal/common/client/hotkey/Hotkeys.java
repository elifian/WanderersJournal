package dev.elifian.journal.common.client.hotkey;

import dev.elifian.journal.common.config.SettingGroup;
import java.util.List;

public final class Hotkeys {

    private static final HotkeyGroup MAP_GROUP = new HotkeyGroup("mapKeys", "Shortcuts of the journal map; a key name such as \"c\" or \"up\", empty for no key.");
    private static final HotkeyGroup DRAWING_GROUP = new HotkeyGroup("drawingKeys", "Shortcuts of the drawing tools on the journal map; a key name such as \"x\" or \"[\", empty for no key.");
    private static final List<HotkeyGroup> GROUPS = List.of(MAP_GROUP, DRAWING_GROUP);

    public static final Hotkey CENTER = MAP_GROUP.add("center", "c", "Centres the map on you and keeps following you");
    public static final Hotkey SCISSORS = MAP_GROUP.add("scissors", "z", "Turns the scissors on or off");
    public static final Hotkey ZOOM_IN = MAP_GROUP.add("zoomIn", "=", "Zooms the map in");
    public static final Hotkey ZOOM_OUT = MAP_GROUP.add("zoomOut", "-", "Zooms the map out");
    public static final Hotkey BIOMES = MAP_GROUP.add("biomes", "b", "Hides the highlighted biome");
    public static final Hotkey SEARCH = MAP_GROUP.add("search", "/", "Puts the cursor in the map search bar");
    public static final Hotkey PAN_UP = MAP_GROUP.add("panUp", "up", "Moves the map up");
    public static final Hotkey PAN_DOWN = MAP_GROUP.add("panDown", "down", "Moves the map down");
    public static final Hotkey PAN_LEFT = MAP_GROUP.add("panLeft", "left", "Moves the map left");
    public static final Hotkey PAN_RIGHT = MAP_GROUP.add("panRight", "right", "Moves the map right");

    public static final Hotkey PEN = DRAWING_GROUP.add("pen", "x", "Turns the pen on or off");
    public static final Hotkey ERASER = DRAWING_GROUP.add("eraser", "v", "Turns the eraser on or off");
    public static final Hotkey STRAIGHT = DRAWING_GROUP.add("straight", "l", "Draws straight lines");
    public static final Hotkey UNDO = DRAWING_GROUP.add("undo", "s", "Removes your last line");
    public static final Hotkey WIDTH = DRAWING_GROUP.add("width", "w", "Changes the line width");
    public static final Hotkey STYLE = DRAWING_GROUP.add("style", "t", "Changes the line style");
    public static final Hotkey VISIBILITY = DRAWING_GROUP.add("visibility", "f", "Changes who sees the line");
    public static final Hotkey PREVIOUS_COLOUR = DRAWING_GROUP.add("previousColour", "[", "Picks the previous dye colour");
    public static final Hotkey NEXT_COLOUR = DRAWING_GROUP.add("nextColour", "]", "Picks the next dye colour");

    private Hotkeys() {
    }

    public static List<SettingGroup> groups() {
        return GROUPS.stream().map(HotkeyGroup::settings).toList();
    }

    public static void refresh() {
        for (HotkeyGroup group : GROUPS) group.refresh();
    }
}
