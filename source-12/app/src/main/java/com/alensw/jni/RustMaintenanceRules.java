package com.alensw.jni;

/**
 * Stateless rules for preference setup and explicit crop/wallpaper actions.
 * Call at settings initialization, menu opening or save, never from rendering or gesture callbacks.
 */
public final class RustMaintenanceRules {
    private RustMaintenanceRules() {}

    static {
        System.loadLibrary("rust_quickpic");
    }

    // preferencePlan input bits describe presence, except LEGACY_DETAILS which is the old boolean value.
    public static final int HAS_SPLIT_BAR = 1, HAS_AUTO_HIDE = 2, HAS_CONTROLS = 4,
            LEGACY_DETAILS = 8, HAS_PROTECT_HIDDEN = 16;
    // The low word describes writes; the high word holds the signed migrated main_theme.
    public static final int ADD_SPLIT_BAR = 1, ADD_AUTO_HIDE = 2, MIGRATE_CONTROLS = 4,
            ADD_PROTECT_HIDDEN = 8, MIGRATE_THEME = 16, ADD_AUTO_BLACK = 32;
    public static final int NO_THEME = 0, LEGACY_NUMERIC_THEME = 1, LEGACY_BLACK_THEME = 2;
    public static final int CROP_RATIO_VALUES = 18;

    /** Plan one transaction without reading Android preferences or writing to disk in Rust. */
    public static native long preferencePlan(int deviceType, int screenBucket, int sdk,
            boolean canHideNavigation, int stored, int themeKind, int numericTheme);

    /** Effective interval in the first slot, then the five fixed menu options. */
    public static int[] slideshowSettings(String stored) {
        long number;
        // Keep Java's locale-independent Character.digit rules, including non-ASCII decimal digits.
        try { number = Long.parseLong(stored); }
        catch (NumberFormatException invalid) { number = Long.MAX_VALUE; }
        return intervalSettings(number);
    }

    private static native int[] intervalSettings(long parsed);

    /** Nine (width, height) aspect pairs followed by the supported resolution pairs. */
    public static native int[] cropPresets(int width, int height, long scaledPixelArea);

    /** Screen width and height, followed by the wallpaper choice (square when unset). */
    public static native int[] wallpaperDimensions(boolean portrait, int screenWidth, int screenHeight,
            int requestedWidth, int requestedHeight);

    /** Match RectF.intersect, including preserving the selection if the rectangles do not overlap. */
    public static native float[] intersectOnSave(float left, float top, float right, float bottom,
            float minX, float minY, float maxX, float maxY);
}
