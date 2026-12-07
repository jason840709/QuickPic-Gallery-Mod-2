package com.alensw.b.c;

import android.content.Context;
import android.os.Build;
import android.os.Environment;
import java.io.File;
import java.util.Locale;

public class b {
    public static final File a = Environment.getExternalStorageDirectory();
    public static final String b = a.getPath();

    public static File a() {
        return new File(a, Build.VERSION.SDK_INT >= 8 ? Environment.DIRECTORY_DOWNLOADS : "Download");
    }

    public static File a(Context context) {
        File external = null;
        try { external = context.getExternalFilesDir(null); }
        catch (RuntimeException unavailable) { /* Removable storage may be unavailable. */ }
        if (prepareDirectory(external)) return external;
        File internal = context.getFilesDir();
        prepareDirectory(internal);
        return internal;
    }

    public static File a(Context context, String str) {
        File directory = a(context);
        // Old releases stored these files immediately above external/files.
        // Keep an existing file in place; new files use the platform files directory.
        File external = null;
        try { external = context.getExternalFilesDir(null); }
        catch (RuntimeException unavailable) { }
        if (external != null && directory.equals(external)) {
            File legacy = new File(external.getParentFile(), str);
            if (legacy.isFile() && legacy.canRead() && legacy.canWrite()) return legacy;
        }
        return new File(directory, str);
    }

    public static File a(File file, String... strArr) {
        int length = strArr.length;
        int i = 0;
        File file2 = file;
        while (i < length) {
            String str = strArr[i];
            i++;
            file2 = file2 == null ? new File(str) : str != null ? new File(file2, str) : file2;
        }
        return file2;
    }

    public static void a(File file) {
        file.listFiles(new c());
        file.delete();
    }

    public static File b(Context context) {
        File external = null;
        try { external = context.getExternalCacheDir(); }
        catch (RuntimeException unavailable) { }
        if (prepareDirectory(external)) return external;
        File internal = context.getCacheDir();
        prepareDirectory(internal);
        return internal;
    }

    /** Also handles a directory disappearing between the platform lookup and use. */
    public static boolean prepareDirectory(File directory) {
        if (directory == null) return false;
        try {
            return (directory.isDirectory() || directory.mkdirs())
                    && directory.isDirectory() && directory.canWrite();
        } catch (RuntimeException unavailable) { return false; }
    }

    public static File b(Context context, String str) {
        return new File(b(context), str);
    }

    public static File c(Context context) {
        File file = new File(b(context), ".temp");
        if (!file.exists()) {
            file.mkdirs();
        } else if (file.lastModified() + 10800000 < System.currentTimeMillis()) {
            a(file);
            file.mkdirs();
        }
        if (prepareDirectory(file)) return file;
        file = new File(context.getCacheDir(), ".temp");
        prepareDirectory(file);
        return file;
    }

    public static File c(Context context, String str) {
        int iLastIndexOf = str.lastIndexOf(File.separatorChar);
        if (iLastIndexOf >= 0 && iLastIndexOf < str.length() - 1) {
            str = str.substring(iLastIndexOf + 1);
        }
        int iLastIndexOf2 = str.lastIndexOf(46);
        if (iLastIndexOf2 != -1) {
            str = str.substring(0, iLastIndexOf2) + str.substring(iLastIndexOf2).toLowerCase(Locale.ENGLISH);
        }
        return new File(c(context), str);
    }
}
