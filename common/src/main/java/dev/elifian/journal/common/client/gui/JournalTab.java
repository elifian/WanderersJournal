package dev.elifian.journal.common.client.gui;

import dev.elifian.journal.common.api.TabEdge;
import dev.elifian.journal.common.api.TabShape;
import dev.elifian.journal.common.api.TabShapes;
import dev.elifian.journal.common.client.gui.JournalSprites.Mask;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

public final class JournalTab {

    public static final int HOVER_PULL = 1;
    public static final int ACTIVE_PULL = 2;

    private static final int FACE_WIDTH = JournalSprites.ICON_SIZE + 2 * JournalSprites.ICON_PADDING;
    public static final int TUCK = FACE_WIDTH + ACTIVE_PULL;
    private static final int FILL_WIDTH = 8;
    private static final float IDLE_SHADE = 0.78f;
    private static final float HOVER_SHADE = 0.92f;
    private static final float DIMMED_SHADE = 0.45f;

    private final TabShape shape;
    private final TabEdge side;
    private final Area art;
    private final Area reach;
    private final Area visible;
    private final boolean mirrored;
    private final int turnX;
    private final int turnY;
    private final @Nullable ResourceLocation icon;
    private final Optional<Integer> tint;
    private final int iconDrop;
    private final Component title;
    private final boolean dimmed;
    private final Runnable press;
    private boolean hovered;
    private float pull;
    private float pullFrom;
    private float pullTarget;
    private long pullNanos;
    private boolean placed;

    public JournalTab(TabShape shape, TabEdge side, JournalArt journalArt, JournalLayout layout, int along, @Nullable ResourceLocation icon, Optional<Integer> tint, Component title, boolean dimmed, Runnable press) {
        shape = TabShapes.get(shape.id());
        int width = width(shape);
        int height = height(shape);
        boolean flipped = side == TabEdge.RIGHT;
        Profile profile = profile(shape, flipped);
        int x = switch (side) {
            case LEFT -> leftX(shape);
            case RIGHT -> layout.mirrorX(shape.offsetX(), width);
            case TOP, BOTTOM -> shape.offsetX();
        };
        int y = side == TabEdge.LEFT || side == TabEdge.RIGHT ? along : 0;
        this.shape = shape;
        this.side = side;
        this.art = new Area(x, y, width, height);
        this.reach = new Area(flipped ? x : x - ACTIVE_PULL, y, width + ACTIVE_PULL, height);
        int outerEdge = x + profile.outer();
        int paperEdge = flipped ? layout.mirrorX(journalArt.paperLeft(), 0) : journalArt.paperLeft();
        int left = flipped ? paperEdge : outerEdge;
        int right = flipped ? outerEdge : paperEdge;
        this.visible = new Area(left, y + profile.top(), right - left, profile.bottom() - profile.top());
        this.mirrored = flipped;
        Area cover = journalArt.cover();
        int inset = layout.leafArt().y() - cover.y();
        this.turnX = side == TabEdge.TOP ? along + height : along;
        this.turnY = side == TabEdge.TOP ? cover.y() + inset - journalArt.paperLeft() : cover.bottom() - inset + journalArt.paperLeft();
        this.icon = icon;
        this.tint = tint;
        this.iconDrop = icon == null ? 0 : journalArt.iconDrop(icon);
        this.title = title;
        this.dimmed = dimmed;
        this.press = press;
    }

    private static int width(TabShape shape) {
        return JournalSprites.mask(shape.texture()).width() / JournalSprites.ART_SCALE;
    }

    private static int height(TabShape shape) {
        return JournalSprites.mask(shape.texture()).height() / JournalSprites.ART_SCALE;
    }

    public static int leftX(TabShape shape) {
        return shape.offsetX() + width(shape) - profile(shape, true).outer() - profile(shape, false).outer();
    }

    public Component title() {
        return title;
    }

    public boolean hovered() {
        return hovered;
    }

    public static float shade(boolean active, boolean hovered) {
        return active ? 1.0f : hovered ? HOVER_SHADE : IDLE_SHADE;
    }

    public void track(GuiGraphics graphics) {
        graphics.pose().pushPose();
        turn(graphics);
        hovered = JournalGui.controls().button(graphics, reach, press);
        graphics.pose().popPose();
    }

    public void renderBody(GuiGraphics graphics, boolean active, int tuck) {
        slide(active);
        JournalSprites.shade(graphics, shade(active, hovered));
        graphics.pose().pushPose();
        turn(graphics);
        JournalGui.translate(graphics, shift(tuck), 0.0f);
        int x = art.x();
        ResourceLocation texture = shape.texture();
        int textureWidth = art.width() * JournalSprites.ART_SCALE;
        int textureHeight = art.height() * JournalSprites.ART_SCALE;
        if (mirrored) {
            JournalSprites.blitMirrored(graphics, texture, x, art.y(), art.width(), art.height(), textureWidth, textureHeight);
        } else {
            JournalSprites.blit(graphics, texture, x, art.y(), art.width(), art.height(), textureWidth, textureHeight);
        }
        int fillX = mirrored ? x - FILL_WIDTH : x + art.width();
        PixelArt.blit(graphics, texture, fillX, art.y(), FILL_WIDTH, art.height(), textureWidth - 1, 0.0f, 1, textureHeight, textureWidth, textureHeight);
        graphics.pose().popPose();
        JournalSprites.unshade(graphics);
    }

    public void renderIcon(GuiGraphics graphics, boolean active, int tuck) {
        if (icon == null) return;
        int shift = Math.round(shift(tuck));
        Area exposed = mirrored ? new Area(visible.x(), visible.y(), visible.width() + shift, visible.height()) : new Area(visible.x() + shift, visible.y(), visible.width() - shift, visible.height());
        if (exposed.width() <= 0) return;
        Area clip = toArt(exposed);
        if (dimmed) JournalSprites.shade(graphics, DIMMED_SHADE);
        JournalGui.scissor(graphics, clip.x(), clip.y(), clip.right(), clip.bottom());
        Area fit = toArt(visible);
        Area face = toArt(new Area(visible.x() + shift, visible.y() - shape.iconLift() + iconDrop, visible.width(), visible.height()));
        PixelArt.tint(tint);
        JournalSprites.centeredIcon(graphics, icon, fit, face);
        PixelArt.tint(Optional.empty());
        graphics.disableScissor();
        if (dimmed) JournalSprites.unshade(graphics);
    }

    private void turn(GuiGraphics graphics) {
        if (side == TabEdge.LEFT || side == TabEdge.RIGHT) return;
        JournalGui.translate(graphics, turnX, turnY);
        JournalGui.rotate(graphics, side == TabEdge.TOP ? 90.0f : -90.0f);
    }

    private Area toArt(Area local) {
        return switch (side) {
            case LEFT, RIGHT -> local;
            case TOP -> new Area(turnX - local.bottom(), turnY + local.x(), local.height(), local.width());
            case BOTTOM -> new Area(turnX + local.y(), turnY - local.right(), local.height(), local.width());
        };
    }

    private void slide(boolean active) {
        float target = active ? ACTIVE_PULL : hovered ? HOVER_PULL : 0;
        long now = Util.getNanos();
        if (!placed) {
            pull = target;
            pullTarget = target;
            placed = true;
        }
        if (target != pullTarget) {
            pullFrom = pull;
            pullTarget = target;
            pullNanos = now;
        }
        float progress = Math.clamp((now - pullNanos) / 1.0e9f / JournalGui.controls().style().tabPullSeconds(), 0.0f, 1.0f);
        pull = Mth.lerp(Tween.Ease.SINE_OUT.apply(progress), pullFrom, pullTarget);
    }

    private float shift(int tuck) {
        float pulled = pull - tuck;
        return mirrored ? pulled : -pulled;
    }

    private static Profile profile(TabShape shape, boolean flipped) {
        Mask tab = JournalSprites.mask(shape.texture()).downscaled(JournalSprites.ART_SCALE);
        int top = tab.height();
        int bottom = 0;
        for (int row = 0; row < tab.height(); row++) {
            if (!rowHasSolid(tab, row)) continue;
            top = Math.min(top, row);
            bottom = row + 1;
        }
        int outer = flipped ? tab.width() : 0;
        for (int row = top; row < bottom; row++) {
            outer = flipped ? Math.min(outer, lastSolid(tab, row, true) + 1) : Math.max(outer, firstSolid(tab, row, false));
        }
        return new Profile(top, bottom, outer);
    }

    private record Profile(int top, int bottom, int outer) {
    }

    private static boolean rowHasSolid(Mask mask, int row) {
        for (int column = 0; column < mask.width(); column++) if (mask.at(column, row)) return true;
        return false;
    }

    private static int firstSolid(Mask mask, int row, boolean flip) {
        for (int column = 0; column < mask.width(); column++) {
            if (mask.at(flip ? mask.width() - 1 - column : column, row)) return column;
        }
        return mask.width();
    }

    private static int lastSolid(Mask mask, int row, boolean flip) {
        for (int column = mask.width() - 1; column >= 0; column--) {
            if (mask.at(flip ? mask.width() - 1 - column : column, row)) return column;
        }
        return -1;
    }
}
