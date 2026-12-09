package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.api.JournalApi;
import dev.elifian.journal.common.api.WorldWrap.Period;
import java.util.List;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

final class Autotile {

    enum Shape {
        CONVEX,
        CONCAVE,
        HORIZONTAL,
        VERTICAL,
        FULL,
        SINGLE_OBJECT
    }

    private Autotile() {
    }

    static void emit(short[] grid, int columns, int rows, TextureSet[] palette, ResourceKey<Level> dimension, List<ResourceLocation> tiles, int firstChunkX, int firstChunkZ, int step, float[] xs, float[] zs) {
        int stride = columns + 2;
        TextureSet unknown = TileTextures.unknown();
        Period period = JournalApi.worldWrap().period(dimension);
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int index = (row + 1) * stride + column + 1;
                TextureSet self = set(palette, grid[index], null);
                if (self == null || !self.drawable()) continue;
                TextureSet north = set(palette, grid[index - stride], unknown);
                TextureSet south = set(palette, grid[index + stride], unknown);
                TextureSet west = set(palette, grid[index - 1], unknown);
                TextureSet east = set(palette, grid[index + 1], unknown);
                TextureSet northWest = set(palette, grid[index - stride - 1], unknown);
                TextureSet northEast = set(palette, grid[index - stride + 1], unknown);
                TextureSet southWest = set(palette, grid[index + stride - 1], unknown);
                TextureSet southEast = set(palette, grid[index + stride + 1], unknown);
                int chunkX = firstChunkX + column * step;
                int chunkZ = firstChunkZ + row * step;
                int variation = variation(chunkX + step, chunkZ + step);
                boolean inside = self.stitchesHorizontally(west) && self.stitchesHorizontally(east) && self.stitchesVertically(north) && self.stitchesVertically(south) && self.stitchesTo(northWest) && self.stitchesTo(northEast) && self.stitchesTo(southWest) && self.stitchesTo(southEast);
                TextureBatch batch = inside ? self.variant(variation) : self.edgeVariant(variation);
                int tint = TileTints.tint(dimension, period, tiles, grid[index], chunkX, chunkZ);
                int cellX = Math.floorDiv(chunkX, step);
                int cellZ = Math.floorDiv(chunkZ, step);
                int x = column * 2;
                int z = row * 2;
                quarter(batch, variation, tint, self, west, north, northWest, east, south, cellX, cellZ, 0, 0, xs[x], zs[z], xs[x + 1], zs[z + 1]);
                quarter(batch, variation, tint, self, east, north, northEast, west, south, cellX, cellZ, 1, 0, xs[x + 1], zs[z], xs[x + 2], zs[z + 1]);
                quarter(batch, variation, tint, self, west, south, southWest, east, north, cellX, cellZ, 0, 1, xs[x], zs[z + 1], xs[x + 1], zs[z + 2]);
                quarter(batch, variation, tint, self, east, south, southEast, west, north, cellX, cellZ, 1, 1, xs[x + 1], zs[z + 1], xs[x + 2], zs[z + 2]);
            }
        }
    }

    static int variation(int chunkX, int chunkZ) {
        return (int) (Mth.getSeed(chunkX, chunkZ, chunkX * chunkZ) & Integer.MAX_VALUE);
    }

    static Shape shape(TextureSet self, TextureSet sideHorizontal, TextureSet sideVertical, TextureSet diagonal, TextureSet farHorizontal, TextureSet farVertical) {
        Shape shape = Shape.CONVEX;
        if (self.stitchesHorizontally(sideHorizontal)) shape = Shape.HORIZONTAL;
        if (self.stitchesVertically(sideVertical)) {
            shape = shape == Shape.HORIZONTAL ? Shape.CONCAVE : Shape.VERTICAL;
            if (shape == Shape.CONCAVE && self.stitchesTo(diagonal)) shape = Shape.FULL;
        }
        if (shape == Shape.CONVEX && !self.stitchesVertically(farVertical) && !self.stitchesHorizontally(farHorizontal)) {
            shape = Shape.SINGLE_OBJECT;
        }
        return shape;
    }

    static int sheetColumn(Shape shape, int partU) {
        return switch (shape) {
            case SINGLE_OBJECT -> partU;
            case CONCAVE -> 2 + partU;
            case CONVEX, VERTICAL -> partU * 3;
            case HORIZONTAL, FULL -> 2 - partU;
        };
    }

    static int sheetRow(Shape shape, int partV) {
        return switch (shape) {
            case CONCAVE, SINGLE_OBJECT -> partV;
            case CONVEX, HORIZONTAL -> 2 + partV * 3;
            case VERTICAL, FULL -> 4 - partV;
        };
    }

    private static TextureSet set(TextureSet[] palette, short index, TextureSet fallback) {
        if (index == 0) return fallback;
        return index < palette.length ? palette[index] : TileTextures.unknown();
    }

    private static void quarter(TextureBatch batch, int variation, int tint, TextureSet self, TextureSet sideHorizontal, TextureSet sideVertical, TextureSet diagonal, TextureSet farHorizontal, TextureSet farVertical, int cellX, int cellZ, int partU, int partV, float x0, float y0, float x1, float y1) {
        Shape shape = shape(self, sideHorizontal, sideVertical, diagonal, farHorizontal, farVertical);
        TextureBatch fill = batch.fill();
        if (shape == Shape.FULL && fill != null) {
            add(fill, tint, Math.floorMod(cellX * 2 + partU, fill.columns()), Math.floorMod(cellZ * 2 + partV, fill.rows()), x0, y0, x1, y1);
            return;
        }
        TextureBatch side = shape == Shape.FULL ? null : ground(self, shape == Shape.CONCAVE ? diagonal : sideHorizontal, variation);
        TextureBatch end = shape == Shape.FULL ? null : ground(self, shape == Shape.CONCAVE ? diagonal : sideVertical, variation);
        TextureBatch blendSide = self.stitchesHorizontally(sideHorizontal) ? blend(self, sideHorizontal, variation) : null;
        TextureBatch blendEnd = self.stitchesVertically(sideVertical) ? blend(self, sideVertical, variation) : null;
        TextureBatch blendCorner = shape == Shape.FULL ? blend(self, diagonal, variation) : null;
        boolean plain = side == null && end == null && blendSide == null && blendEnd == null && blendCorner == null;
        TextureBatch drawn = plain ? batch : batch.composed(new TextureBatch.Grounds(side, end, blendSide, blendEnd, blendCorner));
        add(drawn, tint, sheetColumn(shape, partU), sheetRow(shape, partV), x0, y0, x1, y1);
    }

    private static TextureBatch ground(TextureSet self, TextureSet neighbour, int variation) {
        return self.drawsOver(neighbour) ? neighbour.variant(variation) : null;
    }

    /** The fill a stitched neighbour dithers into this tile's fill near their seam, or null for a plain seam. */
    private static TextureBatch blend(TextureSet self, TextureSet neighbour, int variation) {
        return neighbour != self && self.drawsOver(neighbour) ? neighbour.variant(variation) : null;
    }

    private static void add(TextureBatch batch, int tint, int column, int row, float x0, float y0, float x1, float y1) {
        float columns = batch.columns();
        float rows = batch.rows();
        batch.add(x0, y0, x1, y1, column / columns, row / rows, (column + 1) / columns, (row + 1) / rows, tint);
    }
}
