package dev.elifian.journal.common.module;

import io.netty.buffer.ByteBuf;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public enum JournalModule {

    MINIMAP("minimap", true, true, "The minimap on the screen and its key"),
    MARKERS("markers", true, true, "Markers placed by hand, the markers section and pinned marker tabs"),
    GRAVES("graves", true, true, "A grave marker where a player dies"),
    BLOCK_MARKERS("blockMarkers", true, true, "Blocks turned into markers by the rules in data/<namespace>/wanderers_journal/block_markers and from other mods"),
    TEAMMATES("teammates", true, true, "Teammates on the map beyond tracking range"),
    TARGET("target", true, true, "A marker to be led to by the minimap"),
    DRAWING("drawing", true, true, "Drawing lines on the journal map with the pen"),
    SCRAPS("scraps", true, true, "Tearing scraps out of the journal map with the scissors, their pictures in item frames and the torn patches on the map"),
    SEARCH("search", true, true, "The search bar of the journal map, which shades biomes and boxes structures found by name"),
    EXPORT("export", true, false, "The button that saves the explored map as a PNG under wanderers_journal/maps"),
    HEARSAY("hearsay", false, true, "Places others explored and the player did not, drawn faded until the player goes there"),
    RUMORS("rumors", true, true, "Rumours from data/<namespace>/wanderers_journal/rumors and other mods: dashed circles around places heard of"),
    BESTIARY("bestiary", true, true, "The bestiary of studied creatures"),
    FINDS("finds", false, true, "The finds section: plants, structures and other sights from data/<namespace>/wanderers_journal/finds, recorded with a spyglass"),
    COMPASS("compass", true, true, "The compass attached to a journal: coordinates on the map, marker distances and the recipe that attaches it"),
    ALBUM("album", true, true, "The album: pages with a photograph and notes kept in the journal, in the journal book itself with journal knowledge");

    public static final StreamCodec<ByteBuf, Set<JournalModule>> SET_STREAM_CODEC = ByteBufCodecs.VAR_INT.map(JournalModule::fromMask, JournalModule::mask);

    private final String id;
    private final boolean serverDefault;
    private final boolean clientDefault;
    private final String about;

    JournalModule(String id, boolean serverDefault, boolean clientDefault, String about) {
        this.id = id;
        this.serverDefault = serverDefault;
        this.clientDefault = clientDefault;
        this.about = about;
    }

    public String id() {
        return id;
    }

    public boolean serverDefault() {
        return serverDefault;
    }

    public boolean clientDefault() {
        return clientDefault;
    }

    public String about() {
        return about;
    }

    public static Set<JournalModule> where(Predicate<JournalModule> included) {
        Set<JournalModule> modules = EnumSet.noneOf(JournalModule.class);
        for (JournalModule module : values()) {
            if (included.test(module)) modules.add(module);
        }
        return Collections.unmodifiableSet(modules);
    }

    private static Set<JournalModule> fromMask(int mask) {
        return where(module -> (mask & 1 << module.ordinal()) != 0);
    }

    private static int mask(Set<JournalModule> modules) {
        int mask = 0;
        for (JournalModule module : modules) mask |= 1 << module.ordinal();
        return mask;
    }
}
