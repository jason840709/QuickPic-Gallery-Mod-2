// SPDX-License-Identifier: MIT
package com.alensw.jni;

/**
 * Transitional synchronous JNI adapter for the unchanged EinkResample.Rows API.
 * Existing Rows callbacks still perform Bitmap.getPixels/setPixels, including
 * their ARGB conversion and stride. No decoder, scheduling or bitmap lock changes.
 * This is one migrated algorithm, not completion of the full Rust application.
 */
public final class RustEink {
    private RustEink() { }

    private static final class Library {
        static final boolean AVAILABLE = load();
        private static boolean load() {
            try {
                System.loadLibrary("rust_quickpic");
                return true;
            } catch (UnsatisfiedLinkError unavailable) {
                return false;
            }
        }
    }

    /**
     * Returns false only when the optional library could not be loaded, so the
     * caller can execute the original Java scale method. A successful native call
     * returns true. No exception from nativeScale or a Rows callback is caught.
     * Invoke before the original scale method reads any dimensions.
     *
     * The bridge adds two reusable int row arrays: 4*(sw+dw) payload bytes,
     * at most 327680 bytes for the original dimension limits, plus array headers.
     */
    public static boolean tryScale(EinkResample.Rows source, EinkResample.Rows target,
                                   boolean lanczos) {
        if (!Library.AVAILABLE) return false;
        // Keep these callbacks and their Java exceptions exactly at the original boundary.
        int sw=source.width(), sh=source.height(), dw=target.width(), dh=target.height();
        nativeScale(source, target, sw, sh, dw, dh, lanczos, Runtime.getRuntime().maxMemory());
        return true;
    }

    private static native void nativeScale(EinkResample.Rows source,
                                           EinkResample.Rows target,
                                           int sw, int sh, int dw, int dh,
                                           boolean lanczos, long maxHeap);
}
