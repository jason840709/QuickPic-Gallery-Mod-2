package io.github.jason840709.quickpic;

import android.content.Context;
import android.net.Uri;
import com.alensw.jni.GrantFileProvider;
import java.io.File;

public final class FileProvider extends GrantFileProvider {
    private static volatile Context app;
    @Override protected String suffix() { return ".FileProvider"; }
    @Override public boolean onCreate() { app=getContext(); return true; }

    public static Uri getUriForFile(Context context, File file) {
        return uri(context,".FileProvider",file);
    }
    /** Retained legacy call contract. */
    public static Uri a(String path) {
        Context context=app;
        if (path==null || path.isEmpty() || context==null) return Uri.EMPTY;
        try { return getUriForFile(context,new File(path)); }
        catch (IllegalArgumentException invalid) { return Uri.EMPTY; }
    }
    public static String a(Uri uri) {
        Context context=app;
        if (context==null) return null;
        try { return resolve(context,".FileProvider",uri).getPath(); }
        catch (IllegalArgumentException invalid) { return null; }
    }
}
