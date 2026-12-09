package dev.elifian.journal.common.client.map;

import dev.elifian.journal.common.client.hud.MinimapCorner;

public final class MapSettings {

    public static final double MIN_MINIMAP_WIDTH_PERCENT = 8.0;
    public static final double MAX_MINIMAP_WIDTH_PERCENT = 90.0;
    public static final double MIN_MINIMAP_HEIGHT_PERCENT = 6.0;
    public static final double MAX_MINIMAP_HEIGHT_PERCENT = 90.0;

    public static double zoomStep;
    public static int panStep;
    public static double minScale;
    public static double minChunkPixels;
    public static double maxScale;
    public static double defaultScale;
    public static int regionCacheLimit;
    public static float hearsayFade;
    public static int exportMaxSize;
    public static long exportFrameMillis;
    public static boolean minimapShown;
    public static boolean minimapRequiresJournal;
    public static boolean minimapBiomeName;
    public static MinimapCorner minimapCorner;
    public static double minimapWidthPercent;
    public static double minimapHeightPercent;
    public static double minimapOffsetXPercent;
    public static double minimapOffsetYPercent;

    private MapSettings() {
    }
}
