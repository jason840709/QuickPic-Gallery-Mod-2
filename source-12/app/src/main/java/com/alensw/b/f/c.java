package com.alensw.b.f;

import android.webkit.MimeTypeMap;
import io.github.jason840709.quickpic.QuickApp;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/** File type labels and MIME compatibility for the retained readers and external intents. */
public class c {
    public static final String[][] a = {
        {"jpg", "jpeg", "avif", "png", "gif", "webp", "heic", "heif"},
        {"bmp"},
        {"3gp", "3gpp", "webm", "avi", "mp4", "mkv", "mov", "m4v", "mpeg"},
        {"asf", "divx", "flv", "k3g", "mpg", "m2ts", "mts", "rm", "rmvb", "skm", "ts", "wmv", "3g2"}
    };

    private static final Map<String, Character> FILE_KIND = new HashMap<>(64);
    private static final Map<String, String> MIME_ALIASES = new HashMap<>(16);
    private static boolean mediaFileUnavailable;
    private static Object mediaFile;
    private static Method getFileType;

    static {
        for (int group = 0; group < a.length; group++)
            for (String extension : a[group]) FILE_KIND.put(extension, group < 2 ? 'I' : 'V');
        String[][] aliases = {
            {"asf", "x-ms-asf"}, {"bmp", "x-ms-bmp"}, {"jpg", "jpeg"}, {"mkv", "x-matroska"},
            {"mov", "mp4"}, {"wbmp", "vnd.wap.wbmp"}, {"webm", "x-matroska"}, {"wmv", "x-ms-wmv"}
        };
        for (String[] pair : aliases) MIME_ALIASES.put(pair[0], pair[1]);
    }

    private static char kindOf(String extension) {
        Character kind = FILE_KIND.get(extension);
        return kind == null ? 0 : kind;
    }

    public static char a(String filename) { return kindOf(com.alensw.b.l.b.a(filename, true)); }

    public static String a(String filename, char hint) {
        String extension = com.alensw.b.l.b.a(filename, true);
        char kind = hint == 0 ? kindOf(extension) : hint;
        String prefix = kind == 'V' ? "video/" : "image/";
        String alias = MIME_ALIASES.get(extension);
        if (alias != null && kind != 0) return prefix + alias;
        String platform = MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
        return platform == null ? prefix + extension : platform;
    }

    public static String a(String filename, String mime) {
        if (filename == null || mime == null) return filename;
        String subtype = mime.substring(mime.indexOf('/') + 1);
        return "*".equals(subtype) ? filename : filename + "." + subtype;
    }

    public static String b(String filename) { return a(filename, (char) 0); }

    public static boolean c(String filename) {
        int length = filename.length();
        if (length < 10 || !filename.regionMatches(true, length - 4, ".jpg", 0, 4)) return false;
        return startsWithIgnoreCase(filename, "AlbumArt_{") || startsWithIgnoreCase(filename, "AlbumArt.")
            || (length == 17 && startsWithIgnoreCase(filename, "AlbumArtSmall"))
            || (length == 10 && startsWithIgnoreCase(filename, "Folder"));
    }

    private static boolean startsWithIgnoreCase(String text, String prefix) {
        return text.regionMatches(true, 0, prefix, 0, prefix.length());
    }

    public static boolean d(String extension) {
        synchronized (c.class) {
            if (!mediaFileUnavailable && getFileType == null) {
                try {
                    Class<?> type = Class.forName("android.media.MediaFile");
                    mediaFile = type.newInstance();
                    getFileType = type.getMethod("getFileType", String.class);
                } catch (Throwable unavailable) {
                    mediaFileUnavailable = true;
                }
            }
        }
        try {
            if (getFileType != null && getFileType.invoke(mediaFile, "0." + extension) != null) return true;
        } catch (Throwable unavailable) { /* This optional API is not present on all releases. */ }
        return QuickApp.j == 2 && ("asf".equals(extension) || "divx".equals(extension) || "wmv".equals(extension));
    }
}
