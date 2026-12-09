package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.WanderersJournal;
import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.WorldWrap;
import dev.elifian.journal.common.client.ClientModules;
import dev.elifian.journal.common.client.ClientSettings;
import dev.elifian.journal.common.client.gui.JournalFonts;
import dev.elifian.journal.common.client.gui.JournalSprites;
import dev.elifian.journal.common.client.gui.PixelArt;
import dev.elifian.journal.common.client.map.BackdropSets.Motif;
import dev.elifian.journal.common.client.map.MarginNotes.Book;
import dev.elifian.journal.common.client.map.MarginNotes.NoteList;
import dev.elifian.journal.common.client.map.NoteContexts.NoteContext;
import dev.elifian.journal.common.client.marker.ClientMarkers;
import dev.elifian.journal.common.client.rumor.ClientRumors;
import dev.elifian.journal.common.marker.Marker;
import dev.elifian.journal.common.rumor.RumorCircle;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

final class Parchment {

    private static final ResourceLocation BLEED = WanderersJournal.id("textures/gui/journal/parchment/bleed.png");
    private static final ResourceLocation WEAR = WanderersJournal.id("textures/gui/journal/parchment/wear.png");
    private static final ResourceLocation CREASE = WanderersJournal.id("textures/gui/journal/parchment/crease.png");
    private static final int CELL_TEXELS = 16;
    private static final int PATCH_CELLS = 2;
    private static final int PATCH_TEXELS = CELL_TEXELS * PATCH_CELLS;
    private static final int BLEED_VARIANTS = 4;
    private static final int BLEED_ROWS = 8;
    private static final int NORTH = 0;
    private static final int EAST = 1;
    private static final int SOUTH = 2;
    private static final int WEST = 3;
    private static final int NORTH_EAST = 4;
    private static final int SOUTH_EAST = 5;
    private static final int SOUTH_WEST = 6;
    private static final int NORTH_WEST = 7;
    private static final int WEAR_COLUMNS = 4;
    private static final int WEAR_VARIANTS = 8;
    private static final float WEAR_CHANCE = 0.06f;
    private static final int CREASE_VARIANTS = 2;
    private static final int CREASE_CHUNKS = 64;
    private static final float MAX_MOTIF_CHANCE = 0.5f;
    private static final int MOTIF_SLOT_BLOCKS = 48;
    private static final double MOTIF_SCALE_EXPONENT = 0.5;
    private static final double MOTIF_MAX_TEXEL_PIXELS = 3.0;
    private static final double MOTIF_GAP_BLOCKS = 4.0;
    private static final int NOTE_SLOT_BLOCKS = 256;
    private static final float NOTE_PLACE_SPAN = 0.5f;
    private static final float MAX_NOTE_CHANCE = 0.175f;
    private static final double NOTE_SCALE_EXPONENT = 0.25;
    private static final double NOTE_MAX_TEXT_SCALE = 2.0;
    private static final double NOTE_GAP_BLOCKS = 8.0;
    private static final int NOTE_BIOME_CHUNKS = 6;
    private static final int NOTE_DISTINCT_SLOTS = 4;
    private static final int NOTE_RANK_PERIOD = NOTE_DISTINCT_SLOTS + 1;
    static final int NOTE_HEIGHT = 15;
    static final int NOTE_TOP = 3;
    private static final int NOTE_INK = 0x330000;
    private static final Optional<Integer> NOTE_TINT = Optional.of(NOTE_INK);
    private static final float NOTE_ALPHA = 0xA6 / 255.0f;
    private static final double BAND_SPREAD = 1.3;
    private static final long FADE_MILLIS = 200L;
    private static final int WEAR_SALT = 1;
    private static final int CREASE_SALT = 2;
    private static final int MOTIF_SALT = 3;
    private static final int MOTIF_PLACE_SALT = 4;
    private static final int BLEED_SALT = 5;
    private static final int NOTE_SALT = 6;
    private static final int NOTE_PLACE_SALT = 7;
    private static final int NOTE_PRIORITY_SALT = 8;
    private static final int MOTIF_PRIORITY_SALT = 9;
    private static final int NOTE_BIOME_SALT = 10;

    private static short[] grid = new short[0];
    private static int columns;
    private static int rows;
    private static int firstCellX;
    private static int firstCellZ;
    private static int step;
    private static double pixel;
    private static double originX;
    private static double originY;
    private static double cell;
    private static ResourceKey<Level> dimension = Level.OVERWORLD;
    private static int seed;
    private static double noteRoom;
    private static Book measured = Book.EMPTY;
    private static int widestNote;
    private static final List<Note> SHOWN_NOTES = new ArrayList<>();
    private static final List<MotifPlace> MOTIF_PLACES = new ArrayList<>();
    private static final SlotWindow NOTE_WINDOW = new SlotWindow();
    private static final SlotWindow MOTIF_WINDOW = new SlotWindow();
    private static final Long2ObjectOpenHashMap<FormattedCharSequence> TEXTS = new Long2ObjectOpenHashMap<>();
    /** Font widths of {@link #TEXTS} by slot, -1 when not measured yet. */
    private static final Long2IntOpenHashMap WIDTHS = new Long2IntOpenHashMap();
    private static final List<ReferenceArrayList<FormattedCharSequence>> TAKEN = Stream.generate(ReferenceArrayList<FormattedCharSequence>::new).limit(NOTE_RANK_PERIOD * NOTE_RANK_PERIOD).toList();
    private static final List<ActiveContext> ACTIVE = new ArrayList<>();
    private static List<Motif> placedMotifs = List.of();
    private static Book book = Book.EMPTY;
    private static NoteList notes = NoteList.EMPTY;
    private static @Nullable ResourceKey<Level> laidDimension;
    private static Book laidBook = Book.EMPTY;
    private static List<NoteContext> laidContexts = List.of();
    private static int laidSettings;
    private static int laidModules;
    private static int laidMarkers;
    private static int laidRumors;
    private static long laidMap;
    private static int laidTextures;
    private static int laidFonts;
    private static final Band NOTE_BAND = new Band();
    private static final Band MOTIF_BAND = new Band();

    static {
        WIDTHS.defaultReturnValue(-1);
    }

    private Parchment() {
    }

    static void draw(GuiGraphics graphics, MapView view, short[] tiles, int firstChunkX, int firstChunkZ, int cellStep, int cellColumns, int cellRows) {
        if (!ParchmentSettings.shown || view.scale() * MapRenderer.CHUNK_BLOCKS * cellStep < ParchmentSettings.minCellPixels) {
            return;
        }
        grid = tiles;
        columns = cellColumns;
        rows = cellRows;
        step = cellStep;
        firstCellX = firstChunkX / cellStep;
        firstCellZ = firstChunkZ / cellStep;
        pixel = Minecraft.getInstance().getWindow().getGuiScale();
        double chunkPixels = MapRenderer.CHUNK_BLOCKS * view.scale() * pixel;
        cell = chunkPixels * cellStep;
        originX = Math.round(view.screenX(0.0) * pixel) + firstChunkX * chunkPixels;
        originY = Math.round(view.screenY(0.0) * pixel) + firstChunkZ * chunkPixels;
        dimension = view.dimension();
        double target = view.targetScale() * pixel;
        NOTE_BAND.follow(Math.min(NOTE_MAX_TEXT_SCALE, Math.pow(view.targetScale(), NOTE_SCALE_EXPONENT)) * pixel, target);
        MOTIF_BAND.follow(Math.min(MOTIF_MAX_TEXEL_PIXELS, Math.pow(view.targetScale(), MOTIF_SCALE_EXPONENT)) * pixel, target);
        seed = dimension.location().hashCode();
        book = MarginNotes.book();
        notes = book.forDimension(dimension.location());
        if (sourcesChanged()) {
            TEXTS.clear();
            WIDTHS.clear();
            SHOWN_NOTES.clear();
            NOTE_WINDOW.reset();
            MOTIF_WINDOW.reset();
            collectContexts();
        }
        if (ParchmentSettings.notes && !notes.isEmpty()) collectNotes();
        if (ParchmentSettings.wear) {
            drawWear(graphics);
            drawCreases(graphics);
        }
        if (ParchmentSettings.backdrop) drawBackdrop(graphics, MOTIF_BAND);
        if (ParchmentSettings.bleed) drawBleed(graphics);
        if (!SHOWN_NOTES.isEmpty()) drawNotes(graphics);
    }

    /** Whether anything the note and motif layouts read changed since they were built; the layouts themselves only follow the slot windows. */
    private static boolean sourcesChanged() {
        List<NoteContext> contexts = NoteContexts.all();
        if (dimension == laidDimension && book == laidBook && contexts == laidContexts && ClientSettings.revision() == laidSettings && ClientModules.changes() == laidModules && ClientMarkers.changes() == laidMarkers && ClientRumors.changes() == laidRumors && ClientMapCache.revision() == laidMap && TileTextures.generation() == laidTextures && JournalFonts.revision() == laidFonts) {
            return false;
        }
        laidDimension = dimension;
        laidBook = book;
        laidContexts = contexts;
        laidSettings = ClientSettings.revision();
        laidModules = ClientModules.changes();
        laidMarkers = ClientMarkers.changes();
        laidRumors = ClientRumors.changes();
        laidMap = ClientMapCache.revision();
        laidTextures = TileTextures.generation();
        laidFonts = JournalFonts.revision();
        return true;
    }

    private static void drawWear(GuiGraphics graphics) {
        PixelArt art = PixelArt.begin(graphics, WEAR, WEAR_COLUMNS * PATCH_TEXELS, WEAR_VARIANTS / WEAR_COLUMNS * PATCH_TEXELS);
        for (int row = firstPatch(firstCellZ); row < rows; row += PATCH_CELLS) {
            for (int column = firstPatch(firstCellX); column < columns; column += PATCH_CELLS) {
                int hash = hash(column, row, WEAR_SALT);
                if (!chance(hash, WEAR_CHANCE) || !blank(column, row, PATCH_CELLS)) continue;
                int variant = pick(hash, WEAR_VARIANTS);
                art.quad(x(column, 0), y(row, 0), texels(PATCH_TEXELS), texels(PATCH_TEXELS), variant % WEAR_COLUMNS * PATCH_TEXELS, variant / WEAR_COLUMNS * PATCH_TEXELS, PATCH_TEXELS, PATCH_TEXELS);
            }
        }
        art.end();
    }

    private static void drawCreases(GuiGraphics graphics) {
        PixelArt art = PixelArt.begin(graphics, CREASE, CREASE_VARIANTS * 2 * CELL_TEXELS, CELL_TEXELS);
        for (int column = 0; column < columns; column++) {
            if (Math.floorMod(chunkX(column), CREASE_CHUNKS) != 0) continue;
            for (int row = 0; row < rows; row++) {
                if (!explored(column, row)) {
                    art.quad(x(column, 0), y(row, 0), texels(CELL_TEXELS), texels(CELL_TEXELS), pick(hash(column, row, CREASE_SALT), CREASE_VARIANTS) * CELL_TEXELS, 0, CELL_TEXELS, CELL_TEXELS);
                }
            }
        }
        for (int row = 0; row < rows; row++) {
            if (Math.floorMod(chunkZ(row), CREASE_CHUNKS) != 0) continue;
            for (int column = 0; column < columns; column++) {
                if (!explored(column, row)) {
                    art.quad(x(column, 0), y(row, 0), texels(CELL_TEXELS), texels(CELL_TEXELS), (CREASE_VARIANTS + pick(hash(column, row, CREASE_SALT), CREASE_VARIANTS)) * CELL_TEXELS, 0, CELL_TEXELS, CELL_TEXELS);
                }
            }
        }
        art.end();
    }

    private static void drawBackdrop(GuiGraphics graphics, Band band) {
        List<Motif> motifs = BackdropSets.forDimension(dimension.location());
        if (motifs.isEmpty()) return;
        placeMotifs(motifs);
        float fade = band.fade();
        if (fade < 1.0f) drawMotifs(graphics, motifs, band.previous, 1.0f - fade);
        drawMotifs(graphics, motifs, band.unit, fade);
    }

    private static void placeMotifs(List<Motif> motifs) {
        double mapScale = cell / step / MapRenderer.CHUNK_BLOCKS / pixel;
        double room = Math.pow(MapSettings.minScale, MOTIF_SCALE_EXPONENT - 1.0);
        int largest = 0;
        for (Motif motif : motifs) largest = Math.max(largest, Math.max(motif.width(), motif.height()));
        int reach = Mth.ceil((largest * room + MOTIF_GAP_BLOCKS) / MOTIF_SLOT_BLOCKS) + 1;
        double blocksPerPixel = 1.0 / (mapScale * pixel);
        int firstBlockX = firstCellX * step * MapRenderer.CHUNK_BLOCKS;
        int firstBlockZ = firstCellZ * step * MapRenderer.CHUNK_BLOCKS;
        int firstSlotX = Math.floorDiv(firstBlockX, MOTIF_SLOT_BLOCKS) - reach;
        int firstSlotZ = Math.floorDiv(firstBlockZ, MOTIF_SLOT_BLOCKS) - reach;
        int lastSlotX = Math.floorDiv(firstBlockX + Mth.ceil(columns * cell * blocksPerPixel), MOTIF_SLOT_BLOCKS);
        int lastSlotZ = Math.floorDiv(firstBlockZ + Mth.ceil(rows * cell * blocksPerPixel), MOTIF_SLOT_BLOCKS);
        if (!MOTIF_WINDOW.moveTo(firstSlotX, firstSlotZ, lastSlotX, lastSlotZ) && motifs == placedMotifs) return;
        placedMotifs = motifs;
        MOTIF_PLACES.clear();
        float motifChance = ParchmentSettings.backdropDensity * MAX_MOTIF_CHANCE;
        for (int index = 0; index < motifs.size(); index++) {
            Motif motif = motifs.get(index);
            for (int slotZ = firstSlotZ; slotZ <= lastSlotZ; slotZ++) {
                for (int slotX = firstSlotX; slotX <= lastSlotX; slotX++) {
                    int hash = worldHash(slotX, slotZ, MOTIF_SALT);
                    if (!chance(hash, motifChance) || pick(hash, motifs.size()) != index) continue;
                    double width = motif.width() * room;
                    double height = motif.height() * room;
                    double left = motifLeft(slotX, slotZ, width);
                    double top = motifTop(slotX, slotZ, height);
                    if (motifOutranked(motifs, left, top, left + width, top + height, slotX, slotZ, reach, room, motifChance) || roomExplored(left, top, left + width, top + height) || noted(left, top, left + width, top + height)) {
                        continue;
                    }
                    MOTIF_PLACES.add(new MotifPlace(index, left, top));
                }
            }
        }
    }

    private static void drawMotifs(GuiGraphics graphics, List<Motif> motifs, double unit, float alpha) {
        double mapScale = cell / step / MapRenderer.CHUNK_BLOCKS / pixel;
        float texel = (float) (unit * mapScale);
        JournalSprites.shade(graphics, 1.0f, 1.0f, 1.0f, alpha);
        for (int index = 0; index < motifs.size(); index++) {
            Motif motif = motifs.get(index);
            PixelArt art = PixelArt.begin(graphics, motif.texture(), motif.textureWidth(), motif.textureHeight());
            for (MotifPlace place : MOTIF_PLACES) {
                if (place.motif() == index) {
                    art.quad(screenX(place.left()), screenY(place.top()), motif.width() * texel, motif.height() * texel, motif.u(), motif.v(), motif.width(), motif.height());
                }
            }
            art.end();
        }
        JournalSprites.unshade(graphics);
    }

    private static double motifLeft(int slotX, int slotZ, double width) {
        return slotX * MOTIF_SLOT_BLOCKS + (worldHash(slotX, slotZ, MOTIF_PLACE_SALT) & 0xFFFF) / 65536.0 * Math.max(0.0, MOTIF_SLOT_BLOCKS - width);
    }

    private static double motifTop(int slotX, int slotZ, double height) {
        return slotZ * MOTIF_SLOT_BLOCKS + (worldHash(slotX, slotZ, MOTIF_PLACE_SALT) >>> 16) / 65536.0 * Math.max(0.0, MOTIF_SLOT_BLOCKS - height);
    }

    private static boolean motifOutranked(List<Motif> motifs, double left, double top, double right, double bottom, int slotX, int slotZ, int reach, double room, float motifChance) {
        int priority = worldHash(slotX, slotZ, MOTIF_PRIORITY_SALT);
        for (int dz = -reach; dz <= reach; dz++) {
            for (int dx = -reach; dx <= reach; dx++) {
                int otherX = slotX + dx;
                int otherZ = slotZ + dz;
                if (dx == 0 && dz == 0 || worldHash(otherX, otherZ, MOTIF_PRIORITY_SALT) <= priority) continue;
                int hash = worldHash(otherX, otherZ, MOTIF_SALT);
                if (!chance(hash, motifChance)) continue;
                Motif other = motifs.get(pick(hash, motifs.size()));
                double width = other.width() * room;
                double height = other.height() * room;
                double otherLeft = motifLeft(otherX, otherZ, width);
                double otherTop = motifTop(otherX, otherZ, height);
                if (otherLeft < right + MOTIF_GAP_BLOCKS && otherLeft + width + MOTIF_GAP_BLOCKS > left && otherTop < bottom + MOTIF_GAP_BLOCKS && otherTop + height + MOTIF_GAP_BLOCKS > top) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void drawBleed(GuiGraphics graphics) {
        PixelArt art = PixelArt.begin(graphics, BLEED, BLEED_VARIANTS * CELL_TEXELS, BLEED_ROWS * CELL_TEXELS);
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                if (explored(column, row)) continue;
                boolean north = explored(column, row - 1);
                boolean east = explored(column + 1, row);
                boolean south = explored(column, row + 1);
                boolean west = explored(column - 1, row);
                int u = pick(hash(column, row, BLEED_SALT), BLEED_VARIANTS) * CELL_TEXELS;
                if (north) bleed(art, column, row, u, NORTH);
                if (east) bleed(art, column, row, u, EAST);
                if (south) bleed(art, column, row, u, SOUTH);
                if (west) bleed(art, column, row, u, WEST);
                if (!north && !east && explored(column + 1, row - 1)) bleed(art, column, row, u, NORTH_EAST);
                if (!south && !east && explored(column + 1, row + 1)) bleed(art, column, row, u, SOUTH_EAST);
                if (!south && !west && explored(column - 1, row + 1)) bleed(art, column, row, u, SOUTH_WEST);
                if (!north && !west && explored(column - 1, row - 1)) bleed(art, column, row, u, NORTH_WEST);
            }
        }
        art.end();
    }

    private static void bleed(PixelArt art, int column, int row, int u, int side) {
        art.quad(x(column, 0), y(row, 0), texels(CELL_TEXELS), texels(CELL_TEXELS), u, side * CELL_TEXELS, CELL_TEXELS, CELL_TEXELS);
    }

    private static void collectNotes() {
        double mapScale = cell / step / MapRenderer.CHUNK_BLOCKS / pixel;
        noteRoom = Math.pow(MapSettings.minScale, NOTE_SCALE_EXPONENT - 1.0);
        Font font = JournalFonts.plain();
        if (book != measured) {
            measured = book;
            widestNote = book.widest(font);
            NoteSheet.clear();
        }
        int reach = Mth.ceil((widestNote * noteRoom + NOTE_GAP_BLOCKS) / NOTE_SLOT_BLOCKS) + 1;
        double blocksPerPixel = 1.0 / (mapScale * pixel);
        int firstBlockX = firstCellX * step * MapRenderer.CHUNK_BLOCKS;
        int firstBlockZ = firstCellZ * step * MapRenderer.CHUNK_BLOCKS;
        int firstSlotX = Math.floorDiv(firstBlockX, NOTE_SLOT_BLOCKS) - reach;
        int firstSlotZ = Math.floorDiv(firstBlockZ, NOTE_SLOT_BLOCKS) - reach;
        int lastSlotX = Math.floorDiv(firstBlockX + Mth.ceil(columns * cell * blocksPerPixel), NOTE_SLOT_BLOCKS);
        int lastSlotZ = Math.floorDiv(firstBlockZ + Mth.ceil(rows * cell * blocksPerPixel), NOTE_SLOT_BLOCKS);
        if (!NOTE_WINDOW.moveTo(firstSlotX, firstSlotZ, lastSlotX, lastSlotZ)) return;
        SHOWN_NOTES.clear();
        MOTIF_WINDOW.reset();
        for (int slotZ = firstSlotZ; slotZ <= lastSlotZ; slotZ++) {
            for (int slotX = firstSlotX; slotX <= lastSlotX; slotX++) {
                Note note = note(font, slotX, slotZ);
                if (note != null && !outranked(font, note, slotX, slotZ, reach) && !roomExplored(note.left(), note.top(), note.right(), note.bottom())) {
                    SHOWN_NOTES.add(note);
                }
            }
        }
    }

    private static void drawNotes(GuiGraphics graphics) {
        Font font = JournalFonts.plain();
        for (Note note : SHOWN_NOTES) NoteSheet.entry(font, note.text());
        NoteSheet.upload(graphics, font);
        float fade = NOTE_BAND.fade();
        if (fade < 1.0f) drawNotes(graphics, font, NOTE_BAND.previous, 1.0f - fade);
        drawNotes(graphics, font, NOTE_BAND.unit, fade);
    }

    private static void drawNotes(GuiGraphics graphics, Font font, double unit, float alpha) {
        float glyph = (float) (unit * cell / step / MapRenderer.CHUNK_BLOCKS / pixel);
        JournalSprites.shade(graphics, 1.0f, 1.0f, 1.0f, alpha * NOTE_ALPHA);
        PixelArt.tint(NOTE_TINT);
        PixelArt art = PixelArt.begin(graphics, NoteSheet.TEXTURE, NoteSheet.WIDTH, NoteSheet.HEIGHT);
        for (Note note : SHOWN_NOTES) {
            NoteSheet.Entry entry = NoteSheet.entry(font, note.text());
            art.quad(screenX(note.left()), screenY(note.top()), entry.width() * glyph, entry.height() * glyph, entry.x(), entry.y(), entry.width(), entry.height());
        }
        art.end();
        PixelArt.tint(Optional.empty());
        JournalSprites.unshade(graphics);
    }

    private static @Nullable Note note(Font font, int slotX, int slotZ) {
        if (!hasNote(slotX, slotZ)) return null;
        double left = noteLeft(slotX, slotZ);
        double top = noteTop(slotX, slotZ);
        return new Note(text(slotX, slotZ), left, top, left + width(font, slotX, slotZ) * noteRoom, top + NOTE_HEIGHT * noteRoom);
    }

    private static int width(Font font, int slotX, int slotZ) {
        long slot = ChunkPos.asLong(slotX, slotZ);
        int width = WIDTHS.get(slot);
        if (width >= 0) return width;
        width = font.width(text(slotX, slotZ));
        WIDTHS.put(slot, width);
        return width;
    }

    private static boolean hasNote(int slotX, int slotZ) {
        return chance(worldHash(slotX, slotZ, NOTE_SALT), ParchmentSettings.notesDensity * MAX_NOTE_CHANCE);
    }

    private static double noteLeft(int slotX, int slotZ) {
        return slotX * NOTE_SLOT_BLOCKS + (worldHash(slotX, slotZ, NOTE_PLACE_SALT) & 0xFFFF) / 65536.0 * NOTE_PLACE_SPAN * NOTE_SLOT_BLOCKS;
    }

    private static double noteTop(int slotX, int slotZ) {
        return slotZ * NOTE_SLOT_BLOCKS + (worldHash(slotX, slotZ, NOTE_PLACE_SALT) >>> 16) / 65536.0 * NOTE_PLACE_SPAN * NOTE_SLOT_BLOCKS;
    }

    private static FormattedCharSequence text(int slotX, int slotZ) {
        long slot = ChunkPos.asLong(slotX, slotZ);
        FormattedCharSequence text = TEXTS.get(slot);
        if (text != null) return text;
        int rank = textRank(slotX, slotZ);
        ReferenceArrayList<FormattedCharSequence> taken = TAKEN.get(rank);
        taken.clear();
        for (int dz = -NOTE_DISTINCT_SLOTS; dz <= NOTE_DISTINCT_SLOTS; dz++) {
            for (int dx = -NOTE_DISTINCT_SLOTS; dx <= NOTE_DISTINCT_SLOTS; dx++) {
                if (textRank(slotX + dx, slotZ + dz) > rank && hasNote(slotX + dx, slotZ + dz)) {
                    taken.add(text(slotX + dx, slotZ + dz));
                }
            }
        }
        NoteList context = contextNotes(slotX, slotZ);
        if (context != null) text = context.first(slotX, slotZ, seed, taken);
        if (text == null) text = notes.first(slotX, slotZ, seed, taken);
        if (text == null) text = notes.at(slotX, slotZ, seed);
        TEXTS.put(slot, text);
        return text;
    }

    private static int textRank(int slotX, int slotZ) {
        return Math.floorMod(slotX, NOTE_RANK_PERIOD) * NOTE_RANK_PERIOD + Math.floorMod(slotZ, NOTE_RANK_PERIOD);
    }

    private static @Nullable NoteList contextNotes(int slotX, int slotZ) {
        double left = noteLeft(slotX, slotZ);
        double top = noteTop(slotX, slotZ);
        int blockX = Mth.floor(left);
        int blockZ = Mth.floor(top);
        if (ParchmentSettings.notesEvents) {
            NoteList nearby = nearbyNotes(left, top, blockX, blockZ);
            if (nearby != null) return nearby;
        }
        if (!chance(worldHash(slotX, slotZ, NOTE_BIOME_SALT), ParchmentSettings.notesBiomeChance)) return null;
        ResourceLocation biome = nearestBiome(blockX, blockZ);
        return biome == null ? null : book.forBiome(biome);
    }

    private static @Nullable NoteList nearbyNotes(double left, double top, int blockX, int blockZ) {
        WorldWrap wrap = JournalApi.worldWrap();
        double x = wrap.wrapX(dimension, left);
        double z = wrap.wrapZ(dimension, top);
        for (ActiveContext active : ACTIVE) {
            if (near(active, x, z, blockX, blockZ)) return active.notes();
        }
        return null;
    }

    private static boolean near(ActiveContext active, double x, double z, int blockX, int blockZ) {
        int radius = active.context().radius();
        return switch (active.context().near().type()) {
            case MARKER -> markerNear(active.points(), radius, x, z);
            case RUMOR -> rumorNear(radius, x, z);
            case STRUCTURE -> structureNear(active.context(), blockX, blockZ);
        };
    }

    private static void collectContexts() {
        ACTIVE.clear();
        for (NoteContext context : laidContexts) {
            NoteList contextNotes = book.near(context.id());
            if (contextNotes == null) continue;
            ActiveContext active = new ActiveContext(context, contextNotes, new IntArrayList());
            if (ParchmentSettings.notesEvents && context.near().type() == NoteContexts.Type.MARKER) collectMarkers(active);
            ACTIVE.add(active);
        }
    }

    private static void collectMarkers(ActiveContext active) {
        for (Marker marker : ClientMarkers.all()) {
            if (!marker.dim().equals(dimension) || !active.context().near().accepts(marker)) continue;
            active.points().add(marker.x());
            active.points().add(marker.z());
        }
    }

    private static boolean markerNear(IntArrayList points, int radius, double x, double z) {
        for (int i = 0; i < points.size(); i += 2) {
            if (Math.abs(points.getInt(i) - x) <= radius && Math.abs(points.getInt(i + 1) - z) <= radius) return true;
        }
        return false;
    }

    private static boolean rumorNear(int radius, double x, double z) {
        for (RumorCircle rumor : ClientRumors.all()) {
            if (!rumor.dimension().equals(dimension)) continue;
            double reach = rumor.radius() + radius;
            if (Mth.lengthSquared(rumor.x() - x, rumor.z() - z) <= reach * reach) return true;
        }
        return false;
    }

    private static boolean structureNear(NoteContext context, int blockX, int blockZ) {
        return ClientMapCache.structureNear(dimension, SectionPos.blockToSectionCoord(blockX), SectionPos.blockToSectionCoord(blockZ), context.radius() / MapRenderer.CHUNK_BLOCKS, context.near());
    }

    private record ActiveContext(NoteContext context, NoteList notes, IntArrayList points) {
    }

    private static @Nullable ResourceLocation nearestBiome(int blockX, int blockZ) {
        for (int ring = 0; ring <= NOTE_BIOME_CHUNKS; ring++) {
            for (int dz = -ring; dz <= ring; dz++) {
                int stride = Math.abs(dz) == ring ? 1 : 2 * ring;
                for (int dx = -ring; dx <= ring; dx += stride) {
                    int x = blockX + dx * MapRenderer.CHUNK_BLOCKS;
                    int z = blockZ + dz * MapRenderer.CHUNK_BLOCKS;
                    if (ClientMapCache.hasTile(dimension, x, z)) return ClientMapCache.biomeAt(dimension, x, z);
                }
            }
        }
        return null;
    }

    private static boolean outranked(Font font, Note note, int slotX, int slotZ, int reach) {
        int priority = worldHash(slotX, slotZ, NOTE_PRIORITY_SALT);
        for (int dz = -reach; dz <= reach; dz++) {
            for (int dx = -reach; dx <= reach; dx++) {
                int otherX = slotX + dx;
                int otherZ = slotZ + dz;
                if (dx == 0 && dz == 0 || worldHash(otherX, otherZ, NOTE_PRIORITY_SALT) <= priority || !hasNote(otherX, otherZ)) {
                    continue;
                }
                double left = noteLeft(otherX, otherZ);
                double top = noteTop(otherX, otherZ);
                if (left < note.right() + NOTE_GAP_BLOCKS && left + width(font, otherX, otherZ) * noteRoom > note.left() - NOTE_GAP_BLOCKS && top < note.bottom() + NOTE_GAP_BLOCKS && top + NOTE_HEIGHT * noteRoom > note.top() - NOTE_GAP_BLOCKS) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean roomExplored(double left, double top, double right, double bottom) {
        return ClientMapCache.anyTile(dimension, Math.floorDiv(Mth.floor(left), MapRenderer.CHUNK_BLOCKS), Math.floorDiv(Mth.floor(top), MapRenderer.CHUNK_BLOCKS), Math.floorDiv(Mth.ceil(right) - 1, MapRenderer.CHUNK_BLOCKS), Math.floorDiv(Mth.ceil(bottom) - 1, MapRenderer.CHUNK_BLOCKS));
    }

    private static boolean noted(double left, double top, double right, double bottom) {
        for (Note note : SHOWN_NOTES) {
            if (note.overlaps(left, top, right, bottom)) return true;
        }
        return false;
    }

    private static int firstPatch(int firstCell) {
        return -Math.floorMod(firstCell, PATCH_CELLS);
    }

    private static boolean blank(int column, int row, int size) {
        for (int z = row; z < row + size; z++) {
            for (int x = column; x < column + size; x++) {
                if (explored(x, z)) return false;
            }
        }
        return true;
    }

    private static boolean explored(int column, int row) {
        if (column >= -1 && column <= columns && row >= -1 && row <= rows) {
            return grid[(row + 1) * (columns + 2) + column + 1] != 0;
        }
        return ClientMapCache.hasTile(dimension, chunkX(column) * MapRenderer.CHUNK_BLOCKS, chunkZ(row) * MapRenderer.CHUNK_BLOCKS);
    }

    private static int chunkX(int column) {
        return (firstCellX + column) * step;
    }

    private static int chunkZ(int row) {
        return (firstCellZ + row) * step;
    }

    private static float x(int column, int texel) {
        return (float) ((originX + column * cell + texel * cell / CELL_TEXELS) / pixel);
    }

    private static float y(int row, int texel) {
        return (float) ((originY + row * cell + texel * cell / CELL_TEXELS) / pixel);
    }

    private static float texels(int count) {
        return (float) (count * cell / CELL_TEXELS / pixel);
    }

    private static float screenX(double blockX) {
        return (float) ((originX + (blockX / MapRenderer.CHUNK_BLOCKS - firstCellX * step) * (cell / step)) / pixel);
    }

    private static float screenY(double blockZ) {
        return (float) ((originY + (blockZ / MapRenderer.CHUNK_BLOCKS - firstCellZ * step) * (cell / step)) / pixel);
    }

    private static int hash(int column, int row, int salt) {
        return worldHash(chunkX(column), chunkZ(row), salt);
    }

    private static int worldHash(int x, int z, int salt) {
        long mixed = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ (salt ^ seed) * 0x165667B19E3779F9L;
        mixed = (mixed ^ mixed >>> 31) * 0xBF58476D1CE4E5B9L;
        return (int) (mixed ^ mixed >>> 29);
    }

    private static boolean chance(int hash, float chance) {
        return (hash & 0xFFFF) < chance * 65536.0f;
    }

    private static int pick(int hash, int count) {
        return (hash >>> 16) % count;
    }

    private record Note(FormattedCharSequence text, double left, double top, double right, double bottom) {

        private boolean overlaps(double otherLeft, double otherTop, double otherRight, double otherBottom) {
            return left < otherRight && right > otherLeft && top < otherBottom && bottom > otherTop;
        }
    }

    private record MotifPlace(int motif, double left, double top) {
    }

    /** Slot bounds a cached layout was built for. */
    private static final class SlotWindow {

        private boolean placed;
        private int firstX;
        private int firstZ;
        private int lastX;
        private int lastZ;

        /** Moves the window to these bounds and returns whether the layout inside has to be rebuilt. */
        private boolean moveTo(int firstX, int firstZ, int lastX, int lastZ) {
            if (placed && firstX == this.firstX && firstZ == this.firstZ && lastX == this.lastX && lastZ == this.lastZ) return false;
            placed = true;
            this.firstX = firstX;
            this.firstZ = firstZ;
            this.lastX = lastX;
            this.lastZ = lastZ;
            return true;
        }

        private void reset() {
            placed = false;
        }
    }

    private static final class Band {

        private double unit;
        private double previous;
        private long since;

        private void follow(double desiredPixels, double pixelsPerBlock) {
            double snapped = Math.max(1L, Math.round(desiredPixels));
            double rest = unit * pixelsPerBlock;
            if (unit > 0.0 && rest >= snapped / BAND_SPREAD && rest <= snapped * BAND_SPREAD) return;
            double next = snapped / pixelsPerBlock;
            previous = unit > 0.0 ? unit : next;
            unit = next;
            since = Util.getMillis();
        }

        private float fade() {
            return previous == unit ? 1.0f : Math.clamp((Util.getMillis() - since) / (float) FADE_MILLIS, 0.0f, 1.0f);
        }
    }
}
