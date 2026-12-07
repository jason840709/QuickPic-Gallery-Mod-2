package com.alensw.bean;

import android.net.Uri;
import android.content.ContentResolver;
import android.database.Cursor;
import io.github.jason840709.quickpic.FileProvider;
import io.github.jason840709.quickpic.QuickApp;
import java.io.File;

/** A media item identified by a provider URI rather than a local filename. */
public class UriFile extends CommonFile {
    public static final String[] k = {"_id", "_data", "_display_name", "mime_type", "_size", "date_modified", "datetaken"};

    protected UriFile(char c, Uri uri, String str, long j, long j2, long j3) {
        super(c, uri.getLastPathSegment(), str, 0, j, j2, j3, null, uri);
    }

    public static CommonFile a(char c, Uri uri, String str) {
        return a(c, uri, str, 0L, 0L, 0L);
    }

    /** Resolve a media or SAF URI without losing its original provider identity. */
    public static CommonFile a(char type, Uri uri, String mime, long size, long modified, long taken) {
        String scheme = uri.getScheme();
        if ("file".equals(scheme)) {
            String path = uri.getPath();
            if (path != null) return a(path, type, mime, size, modified, taken);
        } else if ("content".equals(scheme)) {
            ContentResolver resolver = QuickApp.a().getContentResolver();
            String authority = uri.getAuthority();
            if ("media".equals(authority)) {
                Cursor cursor = null;
                try {
                    cursor = resolver.query(uri, k, null, null, null);
                    if (cursor != null && cursor.moveToFirst()) {
                        int id = cursor.getInt(0);
                        String path = cursor.getString(1);
                        String name = cursor.getString(2);
                        if (mime == null) mime = cursor.getString(3);
                        if (size == 0) size = cursor.getLong(4);
                        if (modified == 0) modified = cursor.getLong(5);
                        if (taken == 0) {
                            taken = cursor.getLong(6) / 1000;
                            if (taken == 0) taken = modified;
                        }
                        if (type == 0) type = CommonFile.a(mime, name);
                        return new MediaStoreFile(type, id, name, mime, 0, size, modified, taken, path, uri);
                    }
                } catch (Throwable ignored) {
                    // Missing columns or a revoked grant leave a usable generic URI.
                } finally {
                    if (cursor != null) cursor.close();
                }
            } else if ("io.quickpic.eink.FileProvider".equals(authority)) {
                String path = FileProvider.a(uri);
                if (path != null) return a(path, type, mime, 0, modified, taken);
            } else if (com.alensw.b.j.a.d(uri)) {
                Cursor cursor = null;
                try {
                    cursor = resolver.query(uri, DocumentFolder.w, null, null, null);
                    if (cursor != null && cursor.moveToFirst()) {
                        String documentId = cursor.getString(0);
                        String name = cursor.getString(1);
                        if (mime == null) mime = cursor.getString(2);
                        int flags = cursor.getInt(3);
                        if (size == 0) size = cursor.getLong(4);
                        if (modified == 0) modified = cursor.getLong(5) / 1000;
                        if (taken == 0) {
                            taken = cursor.getLong(6) / 1000;
                            if (taken == 0) taken = modified;
                        }
                        if (type == 0) type = CommonFile.a(mime, name);
                        return new DocumentFile(type, authority, documentId, name, mime, flags,
                                size, modified, taken, null, uri);
                    }
                } catch (Throwable ignored) {
                    // A provider may resolve the URI even without the metadata projection.
                } finally {
                    if (cursor != null) cursor.close();
                }
            }
        }
        return new UriFile(type, uri, mime, size, modified, taken);
    }

    public static CommonFile a(Uri uri) {
        return a((char) 0, uri, (String) null, 0L, 0L, 0L);
    }

    public static LocalFile a(String str, char c, String str2, long j, long j2, long j3) {
        File file = new File(str);
        char cA = c == 0 ? com.alensw.b.f.c.a(str) : c;
        String strA = str2 == null ? com.alensw.b.f.c.a(str, cA) : str2;
        long length = j == 0 ? file.length() : j;
        long jLastModified = j2 == 0 ? file.lastModified() / 1000 : j2;
        return new LocalFile(cA, file.getParent(), file.getName(), strA, 0, length, jLastModified, j3 == 0 ? jLastModified : j3);
    }
}
