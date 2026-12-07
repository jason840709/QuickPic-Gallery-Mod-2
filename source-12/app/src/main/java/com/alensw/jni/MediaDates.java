package com.alensw.jni;

import android.content.Context;
import android.os.Build;
import java.io.File;

/** Android input boundary. The complete date transaction and journal belong to Rust. */
public final class MediaDates {
    static { System.loadLibrary("rust_quickpic"); }
    private MediaDates() {}

    public static void configure(Context context) {
        if (context == null) return;
        try {
            File files = context.getFilesDir();
            if (files != null) configurePosix(files.getAbsolutePath(), Build.VERSION.SDK_INT);
        } catch (RuntimeException unavailable) {
            // The in-memory date index works without a journal directory.
        }
    }

    public static long modified(File file) { return file == null ? 0 : readPosix(file.getAbsolutePath(), 0); }
    public static long created(File file) { return file == null ? 0 : readPosix(file.getAbsolutePath(), 1); }
    public static boolean isNew(File file) { return file != null && readPosix(file.getAbsolutePath(), 2) != 0; }

    // Only used by the legacy scanner's non-POSIX listing fallback. The normal
    // Rust scanner goes directly from readdir to the Rust date transaction.
    public static void observeDirectory(File directory, File[] entries) {
        if (directory == null || entries == null || entries.length > 1_000_000) return;
        String[] names = new String[entries.length];
        for (int i = 0; i < names.length; i++) names[i] = entries[i].getName();
        observePosix(directory.getAbsolutePath(), names);
    }
    private static native void configurePosix(String filesDir, int sdk);
    private static native long readPosix(String path, int query);
    private static native void observePosix(String directory, String[] names);
}
