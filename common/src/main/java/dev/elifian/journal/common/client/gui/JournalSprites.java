package dev.elifian.journal.common.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.elifian.journal.common.WanderersJournal;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

public final class JournalSprites {

    public static final ResourceLocation COVER = texture("book/cover");
    public static final ResourceLocation MAP_SHEET = texture("book/map_sheet");
    public static final ResourceLocation COMPASS = texture("compass/rose");
    public static final ResourceLocation COMPASS_NEEDLE = texture("compass/needle");
    public static final ResourceLocation CENTER = texture("buttons/tools/center");
    public static final ResourceLocation SEARCH = texture("buttons/search");
    public static final ResourceLocation CENTER_ACTIVE = texture("buttons/tools/center_active");
    public static final ResourceLocation PEN = texture("buttons/tools/pen");
    public static final ResourceLocation SCISSORS = texture("buttons/tools/scissors");
    public static final ResourceLocation MAP_SEARCH = texture("buttons/tools/search");
    public static final ResourceLocation MAP_EXPORT = texture("buttons/tools/export");
    public static final int ICON_SIZE = 16;
    public static final int ICON_PADDING = 1;
    public static final int ART_SCALE = 2;

    private static final Map<ResourceLocation, IconBounds> ICON_BOUNDS = new HashMap<>();
    private static final Map<ResourceLocation, Mask> MASKS = new HashMap<>();

    private JournalSprites() {
    }

    public static ResourceLocation tabIcon(String name) {
        return texture("tabs/icons/" + name);
    }

    public static ResourceLocation compassLetters() {
        Minecraft minecraft = Minecraft.getInstance();
        ResourceLocation letters = texture("compass/letters/" + minecraft.getLanguageManager().getSelected());
        return minecraft.getResourceManager().getResource(letters).isPresent() ? letters : texture("compass/letters/en_us");
    }

    public static void blit(GuiGraphics graphics, ResourceLocation texture, float x, float y, float width, float height, int textureWidth, int textureHeight) {
        PixelArt.blit(graphics, texture, x, y, width, height, 0.0f, 0.0f, textureWidth, textureHeight, textureWidth, textureHeight);
    }

    public static void blitMirrored(GuiGraphics graphics, ResourceLocation texture, float x, float y, float width, float height, int textureWidth, int textureHeight) {
        PixelArt.blit(graphics, texture, x, y, width, height, textureWidth, 0.0f, -textureWidth, textureHeight, textureWidth, textureHeight);
    }

    public static void art(GuiGraphics graphics, ResourceLocation texture, float x, float y, float width, float height, float u, float v, int sheetWidth, int sheetHeight) {
        PixelArt.blit(graphics, texture, x, y, width, height, u * ART_SCALE, v * ART_SCALE, width * ART_SCALE, height * ART_SCALE, sheetWidth * ART_SCALE, sheetHeight * ART_SCALE);
    }

    public static void shade(GuiGraphics graphics, float brightness) {
        shade(graphics, brightness, brightness, brightness, 1.0f);
    }

    public static void shade(GuiGraphics graphics, float red, float green, float blue, float alpha) {
//#if MC >= 26.1
        //$$ PixelArt.shade(red, green, blue, alpha);
//#else
        graphics.setColor(red, green, blue, alpha);
//#endif
    }

    public static void unshade(GuiGraphics graphics) {
        shade(graphics, 1.0f, 1.0f, 1.0f, 1.0f);
    }

    public static void icon(GuiGraphics graphics, ResourceLocation icon, int x, int y, int size) {
        int textureSize = bounds(icon).textureSize();
        blit(graphics, icon, x, y, size, size, textureSize, textureSize);
    }

    public static void centeredIcon(GuiGraphics graphics, ResourceLocation icon, Area face) {
        centeredIcon(graphics, icon, face, face);
    }

    public static void centeredIcon(GuiGraphics graphics, ResourceLocation icon, Area fit, Area face) {
        IconBounds bounds = bounds(icon);
        double available = Math.min((double) (fit.width() - 2 * ICON_PADDING) / bounds.width(), (double) (fit.height() - 2 * ICON_PADDING) / bounds.height());
        int size = available >= 1.0 ? ICON_SIZE : Math.max(1, (int) Math.floor(ICON_SIZE * available));
        double factor = (double) size / ICON_SIZE;
        int x = (int) Math.round(face.x() + face.width() / 2.0 - (bounds.minX() + bounds.maxX()) / 2.0 * factor);
        int y = (int) Math.round(face.y() + face.height() / 2.0 - (bounds.minY() + bounds.maxY()) / 2.0 * factor);
        icon(graphics, icon, x, y, size);
    }

    public static IconBounds bounds(ResourceLocation icon) {
        return ICON_BOUNDS.computeIfAbsent(icon, JournalSprites::readBounds);
    }

    public static void forgetIconBounds() {
        ICON_BOUNDS.clear();
        MASKS.clear();
    }

    public static Mask mask(ResourceLocation texture) {
        return MASKS.computeIfAbsent(texture, JournalSprites::readMask);
    }

    private static ResourceLocation texture(String name) {
        return WanderersJournal.id("textures/gui/journal/" + name + ".png");
    }

    private static Mask readMask(ResourceLocation texture) {
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(texture); NativeImage image = NativeImage.read(stream)) {
            boolean[] solid = new boolean[image.getWidth() * image.getHeight()];
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = 0; x < image.getWidth(); x++) {
                    solid[y * image.getWidth() + x] = (image.getPixelRGBA(x, y) >>> 24) != 0;
                }
            }
            return new Mask(image.getWidth(), image.getHeight(), solid);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static IconBounds readBounds(ResourceLocation icon) {
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(icon); NativeImage image = NativeImage.read(stream)) {
            int size = image.getWidth();
            int minX = size;
            int minY = size;
            int maxX = 0;
            int maxY = 0;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    if ((image.getPixelRGBA(x, y) >>> 24) == 0) continue;
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x + 1);
                    maxY = Math.max(maxY, y + 1);
                }
            }
            if (maxX == 0) return new IconBounds(0, 0, ICON_SIZE, ICON_SIZE, size);
            return new IconBounds(minX * ICON_SIZE / size, minY * ICON_SIZE / size, Mth.ceil((double) maxX * ICON_SIZE / size), Mth.ceil((double) maxY * ICON_SIZE / size), size);
        } catch (IOException exception) {
            return new IconBounds(0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        }
    }

    public record Mask(int width, int height, boolean[] solid) {

        public boolean at(int x, int y) {
            return x >= 0 && x < width && y >= 0 && y < height && solid[y * width + x];
        }

        public boolean empty(int x, int y, int width, int height) {
            for (int row = y; row < y + height; row++) {
                for (int column = x; column < x + width; column++) if (at(column, row)) return false;
            }
            return true;
        }

        public Mask downscaled(int factor) {
            int scaledWidth = width / factor;
            int scaledHeight = height / factor;
            boolean[] scaled = new boolean[scaledWidth * scaledHeight];
            for (int y = 0; y < scaledHeight; y++) {
                for (int x = 0; x < scaledWidth; x++) {
                    scaled[y * scaledWidth + x] = !empty(x * factor, y * factor, factor, factor);
                }
            }
            return new Mask(scaledWidth, scaledHeight, scaled);
        }
    }

    public record IconBounds(int minX, int minY, int maxX, int maxY, int textureSize) {

        public int width() {
            return maxX - minX;
        }

        public int height() {
            return maxY - minY;
        }
    }
}
