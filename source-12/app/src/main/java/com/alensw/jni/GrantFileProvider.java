package com.alensw.jni;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.webkit.MimeTypeMap;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.List;
import java.util.Locale;

/** Read-only and grant-only. The authority and the path policy are checked on every open. */
public abstract class GrantFileProvider extends ContentProvider {
    static { System.loadLibrary("rust_quickpic"); }
    private static native int nativeOpenRead(String absolutePath);
    protected abstract String suffix();

    @Override public void attachInfo(Context context, ProviderInfo info) {
        if (info.exported || !info.grantUriPermissions
                || !authority(context, suffix()).equals(info.authority))
            throw new SecurityException("Invalid private file provider configuration");
        super.attachInfo(context, info);
    }
    @Override public boolean onCreate() { return true; }

    protected static String authority(Context context, String suffix) {
        return context.getPackageName() + suffix;
    }
    protected static Uri uri(Context context, String suffix, File input) {
        File file = checked(context, suffix, input);
        return new Uri.Builder().scheme("content").authority(authority(context, suffix))
                .appendPath("document").appendPath(file.getPath()).build();
    }
    protected static File resolve(Context context, String suffix, Uri uri) {
        if (uri == null || !"content".equals(uri.getScheme())
                || !authority(context, suffix).equals(uri.getAuthority())
                || uri.getQuery() != null || uri.getFragment() != null)
            throw new IllegalArgumentException("URI is outside this provider");
        List<String> parts = uri.getPathSegments();
        if (parts.size() != 2 || !"document".equals(parts.get(0)))
            throw new IllegalArgumentException("Unknown document URI");
        File file = checked(context, suffix, new File(parts.get(1)));
        if (!uri.equals(uri(context, suffix, file)))
            throw new IllegalArgumentException("Non-canonical document URI");
        return file;
    }
    private static boolean within(File root, File file) {
        return file.getPath().startsWith(root.getPath() + File.separator);
    }
    private static File checked(Context context, String suffix, File input) {
        try {
            if (input == null || !input.isAbsolute()) throw new IOException("Not absolute");
            File file = input.getCanonicalFile();
            if (!file.isFile()) throw new IOException("Not a readable media file");
            File primary = Environment.getExternalStorageDirectory().getCanonicalFile();
            if (".provider".equals(suffix)) {
                File pictures = new File(primary, "Pictures/QuickPic-Screensaver");
                if (within(pictures, file) && "image/png".equals(type(file))) return file;
            } else {
                // Preserve explicitly selected shared images, including removable storage.
                // No app-private files, arbitrary filesystem roots or other apps' data.
                if (within(primary, file) && sharedRelative(primary, file)) return file;
                File storage = new File("/storage");
                for (File candidate : context.getExternalFilesDirs(null)) {
                    if (candidate == null) continue;
                    File root = candidate.getCanonicalFile();
                    for (int i=0; i<4 && root!=null; i++) root=root.getParentFile();
                    if (root != null && storage.equals(root.getParentFile()) && within(root, file)
                            && sharedRelative(root, file)) return file;
                }
                File cache = context.getExternalCacheDir();
                if (cache != null && within(cache.getCanonicalFile(), file)
                        && type(file).startsWith("image/")) return file;
                File internal = context.getCacheDir().getCanonicalFile();
                if (within(internal, file) && type(file).startsWith("image/")) return file;
            }
        } catch (IOException ignored) { }
        throw new IllegalArgumentException("File is outside the shareable media roots");
    }
    private static boolean sharedRelative(File root, File file) {
        String relative = file.getPath().substring(root.getPath().length()+1);
        return !relative.equalsIgnoreCase("Android") &&
                !relative.toLowerCase(Locale.ROOT).startsWith("android/");
    }
    private static String type(File file) {
        String name=file.getName();
        int dot=name.lastIndexOf('.');
        String type=dot<0?null:MimeTypeMap.getSingleton()
                .getMimeTypeFromExtension(name.substring(dot+1).toLowerCase(Locale.ROOT));
        return type==null?"application/octet-stream":type;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        if (!"r".equals(mode)) throw new FileNotFoundException("Only read access is supported");
        final File file;
        try { file=resolve(getContext(),suffix(),uri); }
        catch (IllegalArgumentException error) { throw new FileNotFoundException("Invalid document"); }
        int fd=nativeOpenRead(file.getPath());
        if (fd<0) throw new FileNotFoundException("Document could not be opened");
        return ParcelFileDescriptor.adoptFd(fd);
    }
    @Override public String getType(Uri uri) { return type(resolve(getContext(),suffix(),uri)); }
    @Override public Cursor query(Uri uri,String[] projection,String selection,String[] args,String sort) {
        File file=resolve(getContext(),suffix(),uri);
        if (projection==null) projection=new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE};
        MatrixCursor cursor=new MatrixCursor(projection,1);
        Object[] values=new Object[projection.length];
        for(int i=0;i<values.length;i++) {
            String column=projection[i];
            if (OpenableColumns.DISPLAY_NAME.equals(column) || "display_name".equals(column)) values[i]=file.getName();
            else if(OpenableColumns.SIZE.equals(column)) values[i]=file.length();
            else if("mime_type".equals(column)) values[i]=type(file);
            else if("last_modified".equals(column)) values[i]=file.lastModified();
        }
        cursor.addRow(values);
        return cursor;
    }
    @Override public Uri insert(Uri uri,ContentValues values) { throw new UnsupportedOperationException(); }
    @Override public int update(Uri uri,ContentValues v,String s,String[] a) { throw new UnsupportedOperationException(); }
    @Override public int delete(Uri uri,String s,String[] a) { throw new UnsupportedOperationException(); }
}
