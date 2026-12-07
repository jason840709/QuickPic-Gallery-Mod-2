package com.alensw.a;

/** MediaStore bucket index and per-folder media identifiers. */
public class am {
    public static final Integer a = -1;
    private static final java.util.concurrent.ConcurrentHashMap g = new java.util.concurrent.ConcurrentHashMap();
    private boolean b;
    private int c;
    private String d;
    private final android.content.ContentResolver e;
    private final java.util.HashMap f = new java.util.HashMap();

    public am(android.content.ContentResolver contentResolver) {
        this.e = contentResolver;
    }

    public static void a(android.content.ContentResolver resolver) {
        String[] columns = {"bucket_id", "_data"};
        bh roots = io.github.jason840709.quickpic.QuickApp.p;
        long started = System.currentTimeMillis();
        for (android.net.Uri uri : ba.e) {
            try (android.database.Cursor rows = resolver.query(uri, columns, "1) GROUP BY (1", null, null)) {
                if (rows == null) continue;
                while (rows.moveToNext()) {
                    int id = rows.getInt(0);
                    String path = rows.getString(1);
                    if (path != null && roots.b(path) && !com.alensw.b.l.b.f(path)) {
                        g.put(com.alensw.b.l.b.d(path), Integer.valueOf(id));
                    }
                }
            } catch (Throwable ignored) {
                // Some MediaStore providers reject the legacy grouped query.
            }
        }
        android.util.Log.d("SysMediaStore", "query: " + g.size() + " albums, used=" + (System.currentTimeMillis() - started));
    }

    public static java.util.ArrayList b() {
        java.util.ArrayList arrayList = new java.util.ArrayList(256);
        try {
            java.util.Enumeration enumerationKeys = g.keys();
            while (enumerationKeys.hasMoreElements()) {
                arrayList.add(enumerationKeys.nextElement());
            }
        } catch (Throwable th) {
        }
        return arrayList;
    }

    public static boolean d(String str) {
        if (str != null) {
            return g.containsKey(str);
        }
        return false;
    }

    @android.annotation.SuppressLint({"DefaultLocale"})
    public static Integer e(String str) {
        if (str == null) {
            return null;
        }
        Integer num = (Integer) g.get(str);
        if (num != null) {
            return num;
        }
        int length = str.length();
        if (length > 1 && str.charAt(length - 1) == java.io.File.separatorChar) {
            str = str.substring(0, length - 1);
        }
        return Integer.valueOf(str.toLowerCase().hashCode());
    }

    @android.annotation.SuppressLint({"DefaultLocale"})
    private void f(String folder) {
        this.d = folder;
        this.c = folder.length();
        this.b = com.alensw.b.l.b.h(folder) || com.alensw.b.l.b.f(folder);
        this.f.clear();
        if (android.os.Build.VERSION.SDK_INT >= 11) return;
        Integer bucket = e(folder);
        boolean byBucket = bucket != null;
        String selection = byBucket ? "bucket_id=?" : "LOWER(_data) LIKE ?";
        String[] args = {byBucket ? bucket.toString() : folder.toLowerCase() + '%'};
        for (android.net.Uri uri : ba.e) {
            try (android.database.Cursor rows = android.provider.MediaStore.Images.Media.query(this.e, uri, ba.j, selection, args, null)) {
                if (rows == null) continue;
                while (rows.moveToNext()) {
                    int mediaId = rows.getInt(0);
                    String path = rows.getString(1);
                    if (path.length() > this.c && (byBucket || path.indexOf(java.io.File.separatorChar, this.c) == -1)) {
                        this.f.put(path.substring(this.c), Integer.valueOf(mediaId));
                    }
                }
            } catch (Throwable ignored) {
                // The per-folder index is optional on old providers.
            }
        }
    }

    public synchronized Integer a(String path) {
        if (path == null || this.d == null || !path.startsWith(this.d)) return null;
        Integer id = (Integer) this.f.get(path.substring(this.c));
        return id != null ? id : this.b ? a : null;
    }

    public synchronized void a() {
        this.f.clear();
        this.d = null;
        this.c = 0;
        this.b = false;
    }

    public synchronized void a(String str, int i) {
        if (this.d != null && str.startsWith(this.d)) {
            this.f.put(str.substring(this.c), Integer.valueOf(i));
        }
    }

    public synchronized void b(String str) {
        String strE = com.alensw.b.l.b.e(str);
        if (this.d == null || !strE.equalsIgnoreCase(this.d)) {
            f(strE);
        }
    }

    public synchronized Integer c(String str) {
        Integer num;
        num = null;
        if (this.d != null && str.startsWith(this.d)) {
            num = (Integer) this.f.remove(str.substring(this.c));
        }
        return num;
    }
}
