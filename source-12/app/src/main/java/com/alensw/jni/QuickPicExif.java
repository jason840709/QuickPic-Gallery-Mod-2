package com.alensw.jni;

import java.io.File;

/** Android bridge for the Rust EXIF registry. Native code duplicates the supplied FD. */
public final class QuickPicExif {
    private QuickPicExif() {}
    static { System.loadLibrary("rust_quickpic"); }
    private static volatile String cacheDirectory;
    public static void setCacheDirectory(File directory) {
        cacheDirectory = directory == null ? null : directory.getAbsolutePath();
    }
    public static native int exifOpenFD(int fd, boolean readOnly);
    public static native void exifClose(int handle);
    public static native int exifGetInfo(int handle, int key);
    public static native Object exifGetValue(int handle, int tag, boolean gps);
    public static native double[] exifGet3RealValue(int handle, int tag, boolean gps);
    public static native byte[] exifGetThumbnail(int handle);
    private static native boolean nativeEdit(int dst, int src, int degrees, String cache);
    public static boolean exifSetDegrees(int handle, int degrees) {
        String cache = cacheDirectory;
        return cache != null && nativeEdit(handle, 0, degrees, cache);
    }
    public static boolean exifSaveTo(int src, int dst) {
        String cache = cacheDirectory;
        return src > 0 && cache != null && nativeEdit(dst, src, 0, cache);
    }
}
