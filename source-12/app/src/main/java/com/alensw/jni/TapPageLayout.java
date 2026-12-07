// SPDX-License-Identifier: MIT
package com.alensw.jni;

/** Geometry only. Zero leaves the image viewer's normal tap action unchanged. */
public final class TapPageLayout {
    public static final int OFF = 0;
    public static final int BOTTOM_CORNERS = 1;
    public static final int SIDES = 2;
    public static final int TOP_BOTTOM = 3;
    public static final int LEFT_SIDE = 4;
    public static final int RIGHT_SIDE = 5;
    public static final int MIDDLE_SIDES = 6;
    public static final int L_SHAPE = 7;
    public static final int COUNT = 8;

    private TapPageLayout() {}

    public static int action(int mode, boolean reversed, float x, float y, int width, int height) {
        int result = action(mode, x, y, width, height);
        return reversed ? -result : result;
    }

    static { System.loadLibrary("rust_quickpic"); }

    public static int action(int mode, float x, float y, int width, int height) {
        return actionNative(mode, x, y, width, height);
    }

    private static native int actionNative(int mode, float x, float y, int width, int height);
}
