package com.alensw.a;

/** MediaStore adapter. Owns projection, Cursor lifetime and platform I/O. The folder/date layers consume its Java models. */
public class ba {
    public static final android.net.Uri a = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
    public static final android.net.Uri b = android.provider.MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
    public static final android.net.Uri c = android.provider.MediaStore.Images.Thumbnails.EXTERNAL_CONTENT_URI;
    public static final android.net.Uri d = android.provider.MediaStore.Video.Thumbnails.EXTERNAL_CONTENT_URI;
    public static final android.net.Uri[] e = {a, b};
    public static final String[] f = {"volume"};
    public static final String[] g = {"bucket_id"};
    public static final String[] h = {"_data"};
    public static final String[] i = {"_id"};
    public static final String[] j = {"_id", "_data"};
    public static final String[] k = {"date_modified", "_size", "mini_thumb_magic", "mime_type"};
    public static final String[] l = {"_data", "date_modified", "datetaken"};
    public static final String[] m = {"_data", "_size"};
    public static final String n = com.alensw.a.e.b + java.io.File.separatorChar + "DCIM" + java.io.File.separatorChar + ".thumbnails" + java.io.File.separatorChar;
    private final android.content.ContentResolver o;
    private final com.alensw.a.am p;
    private final com.alensw.a.an q;
    private final android.media.MediaScannerConnection.MediaScannerConnectionClient r = new com.alensw.a.bb(this);

    public ba(android.content.Context context) {
        this.o = context.getContentResolver();
        this.p = new com.alensw.a.am(this.o);
        this.q = new com.alensw.a.an(context, this.r);
    }

    public static android.net.Uri a(char c2) {
        switch (c2) {
            case 'A':
                return android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
            case 'I':
                return a;
            case 'V':
                return b;
            default:
                return android.os.Build.VERSION.SDK_INT >= 11 ? android.provider.MediaStore.Files.getContentUri("external") : a;
        }
    }

    static com.alensw.a.am a(com.alensw.a.ba baVar) {
        return baVar.p;
    }

    @android.annotation.SuppressLint({"DefaultLocale"})
    public static String c(String str) {
        return com.alensw.b.l.b.e(str).toLowerCase() + '%';
    }

    public int a(android.net.Uri uri, android.content.ContentValues contentValues, String str, String[] strArr) {
        try {
            return this.o.update(uri, contentValues, str, strArr);
        } catch (Throwable th) {
            android.util.Log.e("SysMediaStore", "update: ", th);
            return -1;
        }
    }

    protected int a(android.net.Uri uri, String str, String[] strArr) {
        try {
            return com.alensw.jni.DeleteTiming.mediaDelete(this.o, uri, str, strArr);
        } catch (Throwable th) {
            android.util.Log.e("SysMediaStore", "remove: ", th);
            return -1;
        }
    }

    public Integer a(android.net.Uri uri, String[] columns, String selection, String[] args) {
        try (android.database.Cursor rows = android.provider.MediaStore.Images.Media.query(this.o, uri, columns, selection, args, null)) {
            return rows != null && rows.moveToFirst() ? Integer.valueOf(rows.getInt(0)) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public Integer a(String str, char c2) {
        Integer numA = this.p.a(str);
        if (numA == com.alensw.a.am.a) {
            return null;
        }
        if (numA != null) {
            return numA;
        }
        Integer numA2 = a(a(c2), i, "_data=?", new String[]{str});
        if (numA2 == null) {
            return null;
        }
        this.p.a(str, numA2.intValue());
        return numA2;
    }

    public Long a(android.net.Uri uri, String[] columns, String selection) {
        try (android.database.Cursor rows = android.provider.MediaStore.Images.Media.query(this.o, uri, columns, selection, null)) {
            return rows != null && rows.moveToFirst() ? rows.getLong(0) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public String a(android.net.Uri uri) {
        String strB = null;
        if (uri == null) {
            return null;
        }
        if ("file".equals(uri.getScheme())) {
            return uri.getPath();
        }
        String authority = uri.getAuthority();
        if ("media".equals(authority)) {
            String queryParameter = uri.getQueryParameter("bucketId");
            strB = queryParameter != null ? b(queryParameter) : android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI.equals(uri) ? b((String) null) : b(uri);
        } else if ("downloads".equals(authority)) {
            strB = b(uri);
        } else if (com.alensw.b.j.a.d(uri)) {
            try {
                String strB2 = com.alensw.b.j.a.b(uri);
                int iIndexOf = strB2.indexOf(58);
                if (iIndexOf >= 0) {
                    String strSubstring = strB2.substring(0, iIndexOf);
                    String strSubstring2 = strB2.substring(iIndexOf + 1);
                    String strD = io.github.jason840709.quickpic.QuickApp.p.d(strSubstring);
                    if (strD != null) {
                        strB = new java.io.File(strD, strSubstring2).getPath();
                    } else if ("image".equals(strSubstring)) {
                        strB = b(a, h, "_id=" + strSubstring2);
                    } else if ("video".equals(strSubstring)) {
                        strB = b(b, h, "_id=" + strSubstring2);
                    }
                } else if ("com.android.providers.downloads.documents".equals(authority)) {
                    strB = b(android.content.ContentUris.withAppendedId(android.net.Uri.parse("content://downloads/public_downloads"), Long.valueOf(strB2).longValue()));
                }
            } catch (Throwable th) {
                android.util.Log.e("SysMediaStore", "get path: ", th);
            }
        }
        if (strB != null) {
            return strB;
        }
        android.util.Log.w("SysMediaStore", "get path: " + strB + ", uri=" + uri);
        return strB;
    }

    public java.util.HashMap a(String path, String[] columns) {
        String prefix = com.alensw.b.l.b.e(path);
        Integer bucket = com.alensw.a.am.e(prefix);
        int prefixLength = prefix.length();
        boolean byBucket = bucket != null;
        String selection = byBucket ? "bucket_id=?" : "LOWER(_data) LIKE ?";
        String[] args = {byBucket ? bucket.toString() : c(prefix)};
        int dataColumns = columns.length - 1;
        java.util.HashMap<String, long[]> result = null;
        for (android.net.Uri uri : e) {
            try (android.database.Cursor rows = android.provider.MediaStore.Images.Media.query(this.o, uri, columns, selection, args, null)) {
                if (rows == null || !rows.moveToFirst()) continue;
                if (result == null) result = new java.util.HashMap<>(Math.max(rows.getCount(), 256));
                do {
                    String name = rows.getString(0);
                    if (name.length() > prefixLength && (byBucket || name.indexOf(java.io.File.separatorChar, prefixLength) == -1)) {
                        long[] values = new long[dataColumns];
                        for (int index = 0; index < dataColumns; index++) values[index] = rows.getLong(index + 1);
                        result.put(name.substring(prefixLength), values);
                    }
                } while (rows.moveToNext());
            } catch (Throwable ignored) {
                // A provider failure does not discard metadata already collected.
            }
        }
        return result;
    }

    public void a() {
        this.p.a();
    }

    public void a(String str) {
        this.p.b(str);
    }

    public void a(String str, java.util.ArrayList arrayList) {
        if (str == null || arrayList == null || com.alensw.b.l.b.f(str) || com.alensw.b.l.b.h(str)) {
            return;
        }
        String strE = com.alensw.b.l.b.e(str);
        java.util.Iterator it = arrayList.iterator();
        while (it.hasNext()) {
            this.q.b(strE + ((String) it.next()));
        }
    }

    public boolean a(String str, char c2, boolean z) {
        if (str == null) {
            return false;
        }
        this.q.a(str);
        android.net.Uri uriA = a(c2);
        Integer numC = this.p.c(str);
        if (!z) {
            String str2 = (numC != null ? "_id" : "_data") + "=?";
            String[] strArr = new String[1];
            if (numC != null) {
                str = numC.toString();
            }
            strArr[0] = str;
            return a(uriA, str2, strArr) > 0;
        }
        Integer numA = numC == null ? a(a(c2), i, "_data=?", new String[]{str}) : numC;
        if (numA == null) {
            return false;
        }
        String[] strArr2 = {numA.toString()};
        android.content.ContentValues contentValues = new android.content.ContentValues();
        contentValues.put("_data", "");
        if (a(uriA, contentValues, "_id=?", strArr2) > 0) {
            return a(uriA, "_id=?", strArr2) > 0;
        }
        return false;
    }

    public boolean a(String str, int i2) {
        Integer numA = a(str, 'I');
        if (numA == null) {
            return false;
        }
        String str2 = "_id=" + numA;
        Long lA = a(a, new String[]{"datetaken"}, str2);
        android.content.ContentValues contentValues = new android.content.ContentValues();
        contentValues.put("orientation", Integer.valueOf(i2));
        contentValues.put("date_modified", Integer.valueOf(com.alensw.jni.JniUtils.fuGetFileTime(str)));
        if (lA != null) {
            contentValues.put("datetaken", lA);
        }
        return a(a, contentValues, str2, (String[]) null) > 0;
    }

    public String[] a(String str, char c2, String[] strArr) {
        Integer numA = a(str, c2);
        String str2 = (numA != null ? "_id" : "_data") + "=?";
        String[] strArr2 = new String[1];
        if (numA != null) {
            str = numA.toString();
        }
        strArr2[0] = str;
        return b(a(c2), strArr, str2, strArr2);
    }

    public android.net.Uri b(String path, char mediaType) {
        Integer id = a(path, mediaType);
        return id == null ? null : android.content.ContentUris.withAppendedId(a(mediaType), id.intValue());
    }

    public String b(android.net.Uri uri) {
        try (android.database.Cursor rows = this.o.query(uri, h, null, null, null)) {
            return rows != null && rows.moveToFirst() ? rows.getString(0) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public String b(android.net.Uri uri, String[] columns, String selection) {
        try (android.database.Cursor rows = android.provider.MediaStore.Images.Media.query(this.o, uri, columns, selection, null)) {
            return rows != null && rows.moveToFirst() ? rows.getString(0) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @android.annotation.SuppressLint({"DefaultLocale"})
    public String b(String bucket) {
        android.net.Uri limited = a.buildUpon().appendQueryParameter("limit", "1").build();
        String selection = bucket != null ? "bucket_id=?" : "LOWER(_data) LIKE ?";
        String[] args = {bucket != null ? bucket : com.alensw.a.e.b.toLowerCase() + '%'};
        try (android.database.Cursor rows = android.provider.MediaStore.Images.Media.query(this.o, limited, h, selection, args, "datetaken DESC")) {
            return rows != null && rows.moveToFirst() ? rows.getString(0) : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    protected void b() {
        for (android.net.Uri uri : new android.net.Uri[]{c, d}) {
            a(uri, (String) null, (String[]) null);
        }
        for (android.net.Uri uri2 : e) {
            String str = n + ".thumbdata3-" + uri2.hashCode();
            com.alensw.b.l.b.i(str);
            java.io.File file = new java.io.File(str);
            if (!file.exists()) {
                file.mkdirs();
            }
        }
        com.alensw.b.l.b.i(n + "image_last_thumb");
        com.alensw.b.l.b.i(n + "video_last_thumb");
    }

    public String[] b(android.net.Uri uri, String[] columns, String selection, String[] args) {
        String[] values = null;
        try (android.database.Cursor rows = android.provider.MediaStore.Images.Media.query(this.o, uri, columns, selection, args, null)) {
            if (rows != null && rows.moveToFirst()) {
                values = new String[columns.length];
                for (int index = 0; index < values.length; index++) values[index] = rows.getString(index);
            }
        } catch (Throwable failure) {
            android.util.Log.e("SysMediaStore", "query values: " + failure);
        }
        return values;
    }

    public boolean c() {
        try (android.database.Cursor rows = this.o.query(android.provider.MediaStore.getMediaScannerUri(), f, null, null, null)) {
            if (rows == null || !rows.moveToFirst()) return false;
            String activeVolume = rows.getString(0);
            return activeVolume != null && !activeVolume.isEmpty();
        } catch (Throwable failure) {
            android.util.Log.e("SysMediaStore", "scanning: ", failure);
            return true;
        }
    }

    @android.annotation.SuppressLint({"DefaultLocale"})
    @android.annotation.TargetApi(14)
    public boolean d(String str) {
        if (str == null || str.length() == 0) {
            return false;
        }
        android.content.ContentValues contentValues = new android.content.ContentValues();
        String[] strArr = {c(str)};
        if (android.os.Build.VERSION.SDK_INT >= 16) {
            contentValues.put("media_type", (Integer) 0);
            int i2 = 0;
            for (android.net.Uri uri : e) {
                int iA = a(uri, contentValues, "LOWER(_data) LIKE ?", strArr);
                if (iA < 0) {
                    return false;
                }
                i2 += iA;
            }
            android.util.Log.d("SysMediaStore", "update folder: " + str + ", count=" + i2);
            this.p.a();
            return true;
        }
        contentValues.put("_data", "");
        android.net.Uri[] uriArr = e;
        int length = uriArr.length;
        int i3 = 0;
        int i4 = 0;
        while (i3 < length) {
            int iA2 = a(uriArr[i3], contentValues, "LOWER(_data) LIKE ?", strArr);
            if (iA2 < 0) {
                return false;
            }
            i3++;
            i4 = iA2 + i4;
        }
        android.util.Log.d("SysMediaStore", "update folder: " + str + ", count=" + i4);
        String[] strArr2 = {""};
        for (android.net.Uri uri2 : e) {
            int iA3 = a(uri2, "_data=?", strArr2);
            if (iA3 >= 0) {
                i4 -= iA3;
            }
        }
        android.util.Log.d("SysMediaStore", "folder remain: " + str + ", count=" + i4);
        this.p.a();
        return i4 == 0;
    }

    public int e(String path) {
        int rescans = 0;
        if (android.os.Build.VERSION.SDK_INT >= 16 && !com.alensw.b.l.b.f(path) && !com.alensw.b.l.b.h(path)) {
            try (android.database.Cursor rows = this.o.query(android.provider.MediaStore.Files.getContentUri("external"),
                    new String[]{"media_type", "_data"}, "LOWER(_data) LIKE ?", new String[]{c(path)}, null)) {
                if (rows != null) {
                    while (rows.moveToNext()) {
                        if (rows.getInt(0) != 0) continue;
                        String mediaPath = rows.getString(1);
                        if (mediaPath != null) {
                            this.q.b(mediaPath);
                            rescans++;
                        }
                    }
                }
            } catch (Throwable failure) {
                android.util.Log.e("SysMediaStore", "rescan: ", failure);
            }
        }
        android.util.Log.d("SysMediaStore", "rescan: " + rescans);
        return rescans;
    }

    public void f(String str) {
        if (str == null || com.alensw.b.l.b.f(str) || com.alensw.b.l.b.h(str)) {
            return;
        }
        this.q.b(str);
    }

    public void quickpicForget(String str) {
        if (str != null) {
            this.q.a(str);
            this.p.c(str);
        }
    }

    public void quickpicTimedForget(String str) {
        com.alensw.jni.DeleteTiming.beginCache();
        try {
            quickpicForget(str);
        } finally {
            com.alensw.jni.DeleteTiming.endCache();
        }
    }

    public boolean quickpicTimedMetadata(String str, char c2, boolean z) {
        com.alensw.jni.DeleteTiming.beginMetadata();
        try {
            return a(str, c2, z);
        } finally {
            com.alensw.jni.DeleteTiming.endMetadata();
        }
    }
}
