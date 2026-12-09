package dev.elifian.journal.common.client.gui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.client.gui.JournalSprites.Mask;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

public record JournalArt(Area cover, Area sheet, Area compass, Area needle, int needlePivotX, int needlePivotY, int paperLeft, int paperRight, Map<ResourceLocation, Integer> iconDrops) {

    private static final ResourceLocation LAYOUT = WanderersJournal.id("textures/gui/journal/gui_layout.json");

    public static JournalArt load(ResourceManager resources) {
        try (Reader reader = resources.openAsReader(LAYOUT)) {
            JsonObject layout = JsonParser.parseReader(reader).getAsJsonObject();
            JsonObject sprites = layout.getAsJsonObject("sprites");
            Map<ResourceLocation, Integer> iconDrops = new HashMap<>();
            for (Map.Entry<String, JsonElement> drop : layout.getAsJsonObject("tab_icon_drops").entrySet()) {
                iconDrops.put(JournalSprites.tabIcon(drop.getKey()), drop.getValue().getAsInt());
            }
            JsonObject needle = sprites.getAsJsonObject("compass_needle");
            JsonObject pivot = needle.getAsJsonObject("pivot");
            Area sheet = area(sprites, "map_sheet");
            Mask paper = JournalSprites.mask(JournalSprites.MAP_SHEET);
            int paperLeft = 0;
            int paperRight = paper.width();
            for (int row = 0; row < paper.height(); row++) {
                if (solidCount(paper, row) < paper.width() / 2) continue;
                paperLeft = Math.max(paperLeft, firstSolid(paper, row));
                paperRight = Math.min(paperRight, lastSolid(paper, row) + 1);
            }
            return new JournalArt(area(sprites, "cover"), sheet, area(sprites, "compass"), area(sprites, "compass_needle"), Math.round(pivot.get("x").getAsFloat()), Math.round(pivot.get("y").getAsFloat()), sheet.x() + paperLeft, sheet.x() + paperRight, Map.copyOf(iconDrops));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public int mirrorSum() {
        return 2 * sheet.x() + sheet.width();
    }

    public int iconDrop(ResourceLocation icon) {
        return iconDrops.getOrDefault(icon, 0);
    }

    private static int solidCount(Mask mask, int row) {
        int count = 0;
        for (int column = 0; column < mask.width(); column++) if (mask.at(column, row)) count++;
        return count;
    }

    private static int firstSolid(Mask mask, int row) {
        int column = 0;
        while (column < mask.width() && !mask.at(column, row)) column++;
        return column;
    }

    private static int lastSolid(Mask mask, int row) {
        int column = mask.width() - 1;
        while (column >= 0 && !mask.at(column, row)) column--;
        return column;
    }

    private static Area area(JsonObject sprites, String name) {
        JsonObject sprite = sprites.getAsJsonObject(name);
        return new Area(sprite.get("x").getAsInt(), sprite.get("y").getAsInt(), sprite.get("w").getAsInt(), sprite.get("h").getAsInt());
    }
}
