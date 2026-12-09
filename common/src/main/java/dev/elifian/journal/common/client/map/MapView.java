package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.api.MapKind;
import dev.elifian.journal.common.api.MapProjection;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class MapView implements MapProjection {

    private static final double EASE_SECONDS = 0.07;
    private static final double SETTLED_PIXELS = 0.25;
    private static final double SETTLED_RATIO = 0.001;
    private static final double NANOS_PER_SECOND = 1.0e9;

    private final MapKind kind;
    private ResourceKey<Level> dimension;
    private int left;
    private int top;
    private int width;
    private int height;
    private double centerX;
    private double centerZ;
    private double glideX;
    private double glideZ;
    private boolean gliding;
    private double scale;
    private double targetScale;
    private boolean zoomChanged;
    private double anchorX;
    private double anchorY;
    private long lastTickNanos;
    private double crispGuiScale;

    public MapView(ResourceKey<Level> dimension, MapKind kind) {
        this.dimension = dimension;
        this.kind = kind;
        setScale(compact() ? MapSettings.defaultScale : MapZoomStore.scale(dimension));
    }

    public void setArea(int left, int top, int width, int height) {
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        this.anchorX = left + width / 2.0;
        this.anchorY = top + height / 2.0;
    }

    public void centerOn(double x, double z) {
        centerX = x;
        centerZ = z;
        gliding = false;
    }

    public void glideTo(double x, double z) {
        glideX = x;
        glideZ = z;
        gliding = true;
    }

    public boolean gliding() {
        return gliding;
    }

    public void pan(double screenDx, double screenDy) {
        gliding = false;
        centerX -= screenDx / scale;
        centerZ -= screenDy / scale;
    }

    public void zoom(double notches, double anchorScreenX, double anchorScreenY) {
        double snapped = MapRenderer.nearestCrisp(targetScale * Math.pow(MapSettings.zoomStep, notches));
        targetScale = snapped == targetScale ? MapRenderer.nextCrisp(targetScale, (int) Math.signum(notches)) : snapped;
        anchorX = anchorScreenX;
        anchorY = anchorScreenY;
        zoomChanged = true;
    }

    public void zoomTo(double scale) {
        targetScale = MapRenderer.nearestCrisp(scale);
    }

    public double targetScale() {
        return targetScale;
    }

    public boolean settled() {
        return scale == targetScale;
    }

    public void setScale(double scale) {
        this.scale = MapRenderer.nearestCrisp(scale);
        this.targetScale = this.scale;
    }

    public void tick() {
        long now = Util.getNanos();
        double seconds = lastTickNanos == 0L ? 0.0 : (now - lastTickNanos) / NANOS_PER_SECOND;
        lastTickNanos = now;
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        if (guiScale != crispGuiScale) {
            crispGuiScale = guiScale;
            targetScale = MapRenderer.nearestCrisp(targetScale);
        }
        if (gliding) glide(seconds);
        if (scale == targetScale) {
            if (zoomChanged && !compact()) MapZoomStore.save(dimension, scale);
            zoomChanged = false;
            return;
        }
        double next = scale * Math.pow(targetScale / scale, 1.0 - Math.exp(-seconds / EASE_SECONDS));
        if (Math.abs(next / targetScale - 1.0) < SETTLED_RATIO) next = targetScale;
        double anchorWorldX = centerX + (anchorX - left - width / 2.0) / scale;
        double anchorWorldZ = centerZ + (anchorY - top - height / 2.0) / scale;
        scale = next;
        centerX = anchorWorldX - (anchorX - left - width / 2.0) / scale;
        centerZ = anchorWorldZ - (anchorY - top - height / 2.0) / scale;
    }

    private void glide(double seconds) {
        double ease = 1.0 - Math.exp(-seconds / EASE_SECONDS);
        centerX += (glideX - centerX) * ease;
        centerZ += (glideZ - centerZ) * ease;
        if (Math.hypot(glideX - centerX, glideZ - centerZ) * scale >= SETTLED_PIXELS) return;
        centerX = glideX;
        centerZ = glideZ;
        gliding = false;
    }

    public double centerX() {
        return centerX;
    }

    public double centerZ() {
        return centerZ;
    }

    public void setDimension(ResourceKey<Level> dimension) {
        if (dimension == this.dimension) return;
        this.dimension = dimension;
        if (!compact()) setScale(MapZoomStore.scale(dimension));
    }

    @Override
    public ResourceKey<Level> dimension() {
        return dimension;
    }

    @Override
    public double scale() {
        return scale;
    }

    @Override
    public double screenX(double worldX) {
        return originX() + worldX * scale;
    }

    @Override
    public double screenY(double worldZ) {
        return originY() + worldZ * scale;
    }

    @Override
    public double worldX(double screenX) {
        return (screenX - originX()) / scale;
    }

    @Override
    public double worldZ(double screenY) {
        return (screenY - originY()) / scale;
    }

    private double originX() {
        return wholePixel(left + width / 2.0 - centerX * scale);
    }

    private double originY() {
        return wholePixel(top + height / 2.0 - centerZ * scale);
    }

    private static double wholePixel(double screen) {
        double pixel = Minecraft.getInstance().getWindow().getGuiScale();
        return Math.round(screen * pixel) / pixel;
    }

    @Override
    public int left() {
        return left;
    }

    @Override
    public int top() {
        return top;
    }

    @Override
    public int width() {
        return width;
    }

    @Override
    public int height() {
        return height;
    }

    @Override
    public boolean compact() {
        return kind == MapKind.MINIMAP;
    }

    @Override
    public MapKind kind() {
        return kind;
    }
}
