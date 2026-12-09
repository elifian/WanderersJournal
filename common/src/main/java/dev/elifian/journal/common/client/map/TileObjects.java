package dev.elifian.journal.common.client.map;

import com.mojang.blaze3d.platform.NativeImage;
import dev.elifian.journal.common.WanderersJournal;
import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;
import java.util.function.IntPredicate;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
//#if MC >= 26.1
//$$ import dev.elifian.journal.common.client.render.ImageTextures;
//#else
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif

final class TileObjects {

    private static final int COLUMNS = 4;
    private static final int ROWS = 6;
    private static final String SHEET_SUFFIX = ".png";
    private static final String FILL_SUFFIX = "_fill.png";
    private static final int FULL_COLUMN = 2;
    private static final int FULL_ROW = 4;
    private static final int BIAS = 128;
    private static final int WALL_TOLERANCE = 26;
    private static final int INK = 128;
    private static final int WASH = 200;
    private static final int SAME_COLOUR = 24;
    private static final int FAINT_INK = 100;
    /** Reach of a blend into one side of a seam, in eighths of a quarter. */
    private static final int BLEND_EIGHTHS = 3;
    /** 4x4 ordered dither thresholds; sheet texels map to fixed map texels, so the pattern holds still while panning and zooming. */
    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    private TileObjects() {
    }

    static TextureBatch sheet(ResourceManager manager, ResourceLocation texture) {
        try (InputStream input = manager.open(texture); NativeImage sheet = NativeImage.read(input)) {
            int quarter = sheet.getWidth() / COLUMNS;
            TextureBatch.Pixels pixels = new TextureBatch.Pixels(sheet.getPixelsRGBA(), sheet.getWidth());
            return new TextureBatch(texture, register(texture, objects(sheet, quarter, false)), COLUMNS, ROWS, fill(manager, texture, quarter), pixels);
        } catch (IOException exception) {
            WanderersJournal.LOGGER.warn("Tile sheet {} could not be read: {}", texture, exception.toString());
            return new TextureBatch(texture, register(texture, new NativeImage(1, 1, true)), COLUMNS, ROWS, null, new TextureBatch.Pixels(new int[COLUMNS * ROWS], COLUMNS));
        }
    }

    static TextureBatch composed(ResourceLocation texture, TextureBatch.Pixels sheet, TextureBatch.Pixels side, TextureBatch.Pixels end, TextureBatch.Pixels blendSide, TextureBatch.Pixels blendEnd, TextureBatch.Pixels blendCorner) {
        int width = sheet.width();
        int height = sheet.abgr().length / width;
        int quarter = width / COLUMNS;
        boolean[] exterior = exterior(sheet, quarter);
        NativeImage composed = new NativeImage(width, height, true);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                TextureBatch.Pixels ground = exterior[y * width + x] ? ground(side, end, x, y, quarter) : blendSource(sheet, blendSide, blendEnd, blendCorner, x, y, quarter);
                composed.setPixelRGBA(x, y, ground == null ? sheet.abgr()[y * width + x] : full(ground, x, y, quarter));
            }
        }
        ResourceLocation objects = register(texture, objects(composed, quarter, false));
//#if MC >= 26.1
        //$$ ImageTextures.register(texture, composed);
//#else
        Minecraft.getInstance().getTextureManager().register(texture, new DynamicTexture(composed));
//#endif
        return new TextureBatch(texture, objects, COLUMNS, ROWS, null, null);
    }

    /**
     * The neighbour fill this fill texel takes, or null to keep its own. Each side of a seam swaps half of its texels next to the seam and a
     * quarter at the far edge of the band, never fewer, so no lone dots stray from the mix. Coast ink and other non-fill texels are kept.
     */
    private static TextureBatch.Pixels blendSource(TextureBatch.Pixels sheet, TextureBatch.Pixels side, TextureBatch.Pixels end, TextureBatch.Pixels corner, int x, int y, int quarter) {
        if (side == null && end == null && corner == null) return null;
        if (difference(sheet.abgr()[y * sheet.width() + x], full(sheet, x, y, quarter)) > SAME_COLOUR) return null;
        int toSide = x / quarter % 2 == 0 ? x % quarter : quarter - 1 - x % quarter;
        int toEnd = y / quarter % 2 == 0 ? y % quarter : quarter - 1 - y % quarter;
        int reach = Math.max(1, quarter * BLEND_EIGHTHS / 8);
        int distance = reach;
        TextureBatch.Pixels source = null;
        if (side != null && toSide < distance) {
            distance = toSide;
            source = side;
        }
        if (end != null && toEnd < distance) {
            distance = toEnd;
            source = end;
        }
        if (corner != null && Math.max(toSide, toEnd) < distance) {
            distance = Math.max(toSide, toEnd);
            source = corner;
        }
        if (source == null) return null;
        float share = 0.5f - 0.25f * distance / Math.max(1, reach - 1);
        return (BAYER[(y & 3) * 4 + (x & 3)] + 0.5f) / 16.0f < share ? source : null;
    }

    private static TextureBatch.Pixels ground(TextureBatch.Pixels side, TextureBatch.Pixels end, int x, int y, int quarter) {
        int column = x / quarter;
        int row = y / quarter;
        if (concave(column, row)) return side;
        int toSide = column % 2 == 0 ? x % quarter : quarter - 1 - x % quarter;
        int toEnd = row % 2 == 0 ? y % quarter : quarter - 1 - y % quarter;
        return sideOpen(column, row) && (!endOpen(column, row) || toSide <= toEnd) ? side : end;
    }

    private static int full(TextureBatch.Pixels ground, int x, int y, int quarter) {
        int groundQuarter = ground.width() / COLUMNS;
        int groundX = (FULL_COLUMN - x / quarter % 2) * groundQuarter + x % quarter * groundQuarter / quarter;
        int groundY = (FULL_ROW - y / quarter % 2) * groundQuarter + y % quarter * groundQuarter / quarter;
        return ground.abgr()[groundY * ground.width() + groundX];
    }

    private static boolean concave(int column, int row) {
        return row < 2 && column >= 2;
    }

    private static boolean sideOpen(int column, int row) {
        return !concave(column, row) && (row < 2 || column == 0 || column == COLUMNS - 1);
    }

    private static boolean endOpen(int column, int row) {
        return !concave(column, row) && (row < 2 || row == 2 || row == ROWS - 1);
    }

    private static boolean[] exterior(TextureBatch.Pixels sheet, int quarter) {
        boolean[] exterior = new boolean[sheet.abgr().length];
        int[] stack = new int[quarter * quarter];
        for (int row = 0; row < ROWS; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                if (column >= 1 && column <= 2 && row >= 3 && row <= 4) continue;
                int size = 0;
                int sideX = column % 2 == 0 ? 0 : quarter - 1;
                int endY = row % 2 == 0 ? 0 : quarter - 1;
                boolean sideOpen = sideOpen(column, row);
                boolean endOpen = endOpen(column, row);
                if (concave(column, row)) size = flood(sheet, exterior, stack, size, column, row, sideX, endY, quarter);
                for (int i = 0; i < quarter; i++) {
                    if (sideOpen) size = flood(sheet, exterior, stack, size, column, row, sideX, i, quarter);
                    if (endOpen) size = flood(sheet, exterior, stack, size, column, row, i, endY, quarter);
                }
                while (size > 0) {
                    int pixel = stack[--size];
                    int localX = pixel % quarter;
                    int localY = pixel / quarter;
                    if (localX > 0) size = flood(sheet, exterior, stack, size, column, row, localX - 1, localY, quarter);
                    if (localX < quarter - 1) size = flood(sheet, exterior, stack, size, column, row, localX + 1, localY, quarter);
                    if (localY > 0) size = flood(sheet, exterior, stack, size, column, row, localX, localY - 1, quarter);
                    if (localY < quarter - 1) size = flood(sheet, exterior, stack, size, column, row, localX, localY + 1, quarter);
                }
            }
        }
        return exterior;
    }

    private static int flood(TextureBatch.Pixels sheet, boolean[] exterior, int[] stack, int size, int column, int row, int localX, int localY, int quarter) {
        int index = (row * quarter + localY) * sheet.width() + column * quarter + localX;
        if (exterior[index]) return size;
        int pixel = sheet.abgr()[index];
        int plain = sheet.abgr()[((FULL_ROW - row % 2) * quarter + localY) * sheet.width() + (FULL_COLUMN - column % 2) * quarter + localX];
        if (alpha(pixel) >= WASH || difference(pixel, plain) <= SAME_COLOUR) return size;
        if (alpha(pixel) > alpha(plain) && alpha(pixel) < FAINT_INK) return size;
        exterior[index] = true;
        stack[size] = localY * quarter + localX;
        return size + 1;
    }

    static boolean seamsMatch(TextureBatch first, TextureBatch second) {
        int quarter = first.pixels().width() / COLUMNS;
        return linesMatch(first, second, x -> x == 2 * quarter - 1 || x == 2 * quarter || x == 4 * quarter - 1, y -> y == 0 || y == 2 * quarter - 1 || y == 4 * quarter - 1 || y == 4 * quarter);
    }

    static boolean quarterEdgesMatch(TextureBatch first, TextureBatch second) {
        int quarter = first.pixels().width() / COLUMNS;
        IntPredicate edge = position -> position % quarter == 0 || position % quarter == quarter - 1;
        return linesMatch(first, second, edge, edge);
    }

    private static boolean linesMatch(TextureBatch first, TextureBatch second, IntPredicate column, IntPredicate row) {
        if (first.fill() != null || second.fill() != null) return false;
        TextureBatch.Pixels a = first.pixels();
        TextureBatch.Pixels b = second.pixels();
        if (a.width() != b.width() || a.abgr().length != b.abgr().length) return false;
        int width = a.width();
        int height = a.abgr().length / width;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (!column.test(x) && !row.test(y)) continue;
                int own = a.abgr()[y * width + x];
                int other = b.abgr()[y * width + x];
                if ((alpha(own) != 0 || alpha(other) != 0) && difference(own, other) > SAME_COLOUR) return false;
            }
        }
        return true;
    }

    private static int difference(int first, int second) {
        int sum = 0;
        for (int shift = 0; shift < 32; shift += 8) sum += Math.abs((first >>> shift & 0xFF) - (second >>> shift & 0xFF));
        return sum;
    }

    private static TextureBatch fill(ResourceManager manager, ResourceLocation sheet, int quarter) {
        ResourceLocation texture = sheet.withPath(path -> path.substring(0, path.length() - SHEET_SUFFIX.length()) + FILL_SUFFIX);
        Optional<Resource> resource = manager.getResource(texture);
        if (resource.isEmpty()) return null;
        try (InputStream input = resource.get().open(); NativeImage fill = NativeImage.read(input)) {
            if (quarter == 0 || fill.getWidth() % quarter != 0 || fill.getHeight() % quarter != 0) {
                WanderersJournal.LOGGER.warn("Tile fill {} is {}x{}, its sides must be multiples of {}", texture, fill.getWidth(), fill.getHeight(), quarter);
                return null;
            }
            return new TextureBatch(texture, register(texture, objects(fill, quarter, true)), fill.getWidth() / quarter, fill.getHeight() / quarter, null, null);
        } catch (IOException exception) {
            WanderersJournal.LOGGER.warn("Tile fill {} could not be read: {}", texture, exception.toString());
            return null;
        }
    }

    private static ResourceLocation register(ResourceLocation texture, NativeImage objects) {
        ResourceLocation id = WanderersJournal.id("tile_objects/" + texture.getNamespace() + "/" + texture.getPath());
//#if MC >= 26.1
        //$$ ImageTextures.register(id, objects);
//#else
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(objects));
//#endif
        return id;
    }

    private static NativeImage objects(NativeImage image, int quarter, boolean seamless) {
        int width = image.getWidth();
        int height = image.getHeight();
        boolean[] object = new boolean[width * height];
        boolean[] ink = new boolean[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int alpha = alpha(image.getPixelRGBA(x, y));
                object[y * width + x] = alpha > 0 && (seamless || !wall(image, x, y, quarter));
                ink[y * width + x] = alpha >= INK;
            }
        }
        NativeImage bounds = new NativeImage(width, height, true);
        int[] stack = new int[width * height];
        int[] unwrappedX = new int[width * height];
        int[] unwrappedY = new int[width * height];
        boolean[] visited = new boolean[width * height];
        for (int start = 0; start < object.length; start++) {
            if (object[start] && !visited[start]) {
                fill(bounds, object, ink, visited, stack, unwrappedX, unwrappedY, start, width, quarter, seamless);
            }
        }
        return bounds;
    }

    private static void fill(NativeImage bounds, boolean[] object, boolean[] ink, boolean[] visited, int[] stack, int[] unwrappedX, int[] unwrappedY, int start, int width, int quarter, boolean seamless) {
        int startX = start % width;
        int startY = start / width;
        boolean patch = !seamless && startX >= quarter && startX < 3 * quarter && startY >= 3 * quarter && startY < 5 * quarter;
        boolean wrap = seamless || patch;
        int regionX = seamless ? 0 : patch ? quarter : startX / quarter * quarter;
        int regionY = seamless ? 0 : patch ? 3 * quarter : startY / quarter * quarter;
        int regionWidth = seamless ? width : patch ? 2 * quarter : quarter;
        int regionHeight = seamless ? object.length / width : regionWidth;
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int size = 0;
        int count = 0;
        boolean inked = false;
        stack[size++] = start;
        visited[start] = true;
        unwrappedX[start] = startX;
        unwrappedY[start] = startY;
        while (count < size) {
            int index = stack[count++];
            int x = unwrappedX[index];
            int y = unwrappedY[index];
            inked |= ink[index];
            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int localX = x + dx - regionX;
                    int localY = y + dy - regionY;
                    if (wrap) {
                        localX = Math.floorMod(localX, regionWidth);
                        localY = Math.floorMod(localY, regionHeight);
                    } else if (localX < 0 || localY < 0 || localX >= regionWidth || localY >= regionHeight) {
                        continue;
                    }
                    int neighbour = (regionY + localY) * width + regionX + localX;
                    if (!object[neighbour] || visited[neighbour]) continue;
                    visited[neighbour] = true;
                    unwrappedX[neighbour] = x + dx;
                    unwrappedY[neighbour] = y + dy;
                    stack[size++] = neighbour;
                }
            }
        }
        if (!inked) return;
        boolean mass = maxX - minX >= quarter || maxY - minY >= quarter;
        for (int i = 0; i < size; i++) {
            int index = stack[i];
            int realX = index % width;
            int realY = index / width;
            if (mass) {
                int localX = realX % quarter;
                int localY = realY % quarter;
                bounds.setPixelRGBA(realX, realY, biased(localY + 1) << 24 | biased(localX + 1) << 16 | biased(localY) << 8 | biased(localX));
                continue;
            }
            int originX = unwrappedX[index] - realX + realX / quarter * quarter;
            int originY = unwrappedY[index] - realY + realY / quarter * quarter;
            bounds.setPixelRGBA(realX, realY, biased(maxY + 1 - originY) << 24 | biased(maxX + 1 - originX) << 16 | biased(minY - originY) << 8 | biased(minX - originX));
        }
    }

    private static int biased(int offset) {
        return Math.clamp(offset + BIAS, 1, 255);
    }

    private static boolean wall(NativeImage sheet, int x, int y, int quarter) {
        int column = x / quarter;
        int row = y / quarter;
        int own = sheet.getPixelRGBA(x, y);
        int plain = sheet.getPixelRGBA((FULL_COLUMN - column % 2) * quarter + x % quarter, (FULL_ROW - row % 2) * quarter + y % quarter);
        if (alpha(plain) == 0) return true;
        return difference(own, plain) > WALL_TOLERANCE;
    }

    private static int alpha(int abgr) {
        return abgr >>> 24;
    }
}
