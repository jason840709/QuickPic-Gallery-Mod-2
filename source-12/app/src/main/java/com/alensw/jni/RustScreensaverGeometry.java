// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.graphics.Matrix;
import android.graphics.Rect;

/** The native side plans the crop. Android owns the preview and bitmap. */
public final class RustScreensaverGeometry {
    private RustScreensaverGeometry() {}

    private static final class Library {
        static final boolean AVAILABLE = load();

        private static boolean load() {
            try {
                System.loadLibrary("rust_quickpic");
                return true;
            } catch (LinkageError unavailable) {
                return false;
            }
        }
    }

    public static final class Plan {
        public final ScreensaverImage.Crop crop;
        public final Rect region;
        public final int sample;

        private Plan(ScreensaverImage.Crop crop, Rect region, int sample) {
            this.crop = crop;
            this.region = region;
            this.sample = sample;
        }
    }

    private static ScreensaverImage.Crop fromValues(double[] values) {
        return new ScreensaverImage.Crop(values[0], values[1], values[2], values[3]);
    }

    public static ScreensaverImage.Crop centered(int sw, int sh, int w, int h) {
        if (!Library.AVAILABLE) return null;
        try {
            double[] result = center(sw, sh, w, h);
            return result == null ? null : fromValues(result);
        } catch (LinkageError unavailable) {
            return null;
        }
    }

    public static Plan plan(ScreensaverImage.Crop selection, int rw, int rh, int orientation,
                            int width, int height) {
        if (!Library.AVAILABLE) return null;
        try {
            double[] request = selection == null ? null
                    : new double[]{selection.left, selection.top, selection.width, selection.height};
            double[] result = computePlan(request, rw, rh, orientation, width, height);
            if (result == null) return null;
            return new Plan(selection == null ? fromValues(result) : selection,
                    new Rect((int)result[4], (int)result[5], (int)result[6], (int)result[7]),
                    (int)result[8]);
        } catch (LinkageError unavailable) {
            return null;
        }
    }

    public static Matrix matrix(Rect region, int dw, int dh, int rw, int rh, int orientation,
                                ScreensaverImage.Crop crop, int width, int height) {
        if (!Library.AVAILABLE || region == null || crop == null) return null;
        try {
            float[] result = affine(region.left, region.top, region.width(), region.height(),
                    dw, dh, rw, rh, orientation, crop.left, crop.top, crop.width, crop.height,
                    width, height);
            if (result == null) return null;
            Matrix transform = new Matrix();
            transform.setValues(result);
            return transform;
        } catch (LinkageError unavailable) {
            return null;
        }
    }

    private static native double[] center(int sw, int sh, int width, int height);
    private static native double[] computePlan(double[] selection, int rw, int rh, int orientation,
                                               int width, int height);
    private static native float[] affine(int left, int top, int regionWidth, int regionHeight,
                                         int dw, int dh, int rw, int rh, int orientation,
                                         double cropLeft, double cropTop, double cropWidth,
                                         double cropHeight, int width, int height);
}
