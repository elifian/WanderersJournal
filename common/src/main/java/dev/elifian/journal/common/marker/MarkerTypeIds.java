package dev.elifian.journal.common.marker;

import dev.elifian.journal.common.WanderersJournal;
import java.util.Map;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;

public final class MarkerTypeIds {

    public static final ResourceLocation FLAG = WanderersJournal.id("flag");
    public static final ResourceLocation CAVE = WanderersJournal.id("cave");
    public static final ResourceLocation PORTAL = WanderersJournal.id("portal");
    public static final ResourceLocation HOUSE = WanderersJournal.id("house");
    public static final ResourceLocation GRAVE = WanderersJournal.id("grave");
    public static final ResourceLocation SKULL = WanderersJournal.id("skull");
    public static final ResourceLocation CROSS = WanderersJournal.id("cross");
    public static final ResourceLocation TITLE = WanderersJournal.id("title");

    private static final Set<ResourceLocation> OWN = Set.of(FLAG, CAVE, PORTAL, HOUSE, GRAVE, SKULL, CROSS, TITLE);
    private static final Set<String> COLOUR_SUFFIXES = Set.of("red", "orange", "yellow", "green", "cyan", "blue", "purple", "white");
    private static final Map<String, ResourceLocation> ATLAS = Map.ofEntries(
            Map.entry("google", CROSS),
            Map.entry("red_x_small", CROSS),
            Map.entry("red_x_large", CROSS),
            Map.entry("scroll", FLAG),
            Map.entry("tower", FLAG),
            Map.entry("mansion", FLAG),
            Map.entry("monument", FLAG),
            Map.entry("bastion", FLAG),
            Map.entry("end_city", FLAG),
            Map.entry("end_city_far", FLAG),
            Map.entry("sword", FLAG),
            Map.entry("village", HOUSE),
            Map.entry("bed", HOUSE),
            Map.entry("diamond", CAVE),
            Map.entry("pickaxe", CAVE),
            Map.entry("nether_portal", PORTAL),
            Map.entry("tomb", GRAVE),
            Map.entry("skull", SKULL));

    private MarkerTypeIds() {
    }

    public static boolean isOwn(ResourceLocation type) {
        return OWN.contains(type);
    }

    public static Set<ResourceLocation> own() {
        return OWN;
    }

    public static ResourceLocation fromAtlas(ResourceLocation type) {
        if (isOwn(type)) return type;
        String name = type.getPath();
        if (name.startsWith("aa/")) name = name.substring(3);
        int split = name.lastIndexOf('_');
        if (split > 0 && COLOUR_SUFFIXES.contains(name.substring(split + 1))) name = name.substring(0, split);
        return ATLAS.getOrDefault(name, FLAG);
    }
}
