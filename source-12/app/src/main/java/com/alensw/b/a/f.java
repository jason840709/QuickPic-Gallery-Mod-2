package com.alensw.b.a;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteDatabaseCorruptException;
import android.os.Build;
import android.util.Log;
import java.io.File;
import java.util.ArrayList;

/** SQLite-backed document index. Handles schema, expiry and rebuild on the Android side. */
public class f {
    private static final String TAG = "FileCache";
    private static final String TABLE = "cache";
    private static final String BY_ID = "document_id=?";
    private static final String[] f = {"document_id", "_size", "_data"};
    protected boolean a;
    protected boolean b;
    protected SQLiteDatabase c;
    protected File d;
    protected long e = 512L << 20;

    public static boolean a(long first, long second, int tolerance) {
        long delta = Math.abs(first - second);
        return delta <= 86400 && delta % 3600 <= Math.abs(tolerance);
    }

    public static boolean a(File database) {
        boolean deleted = false;
        try {
            if (Build.VERSION.SDK_INT >= 16) return SQLiteDatabase.deleteDatabase(database);
            deleted = database.delete();
            for (String suffix : new String[]{"-shm", "-wal", "-journal"}) {
                deleted |= new File(database.getPath() + suffix).delete();
            }
        } catch (Throwable failure) { Log.e(TAG, "delete: ", failure); }
        return deleted;
    }

    public static void b(SQLiteDatabase database) {
        if (database != null) try { database.close(); }
        catch (Throwable failure) { Log.e(TAG, "close: ", failure); }
    }

    public static File c(Context context, String name) {
        return new File(com.alensw.b.c.b.b(context), "." + name);
    }

    public File a(String id, long modified) {
        File payload = null;
        String[] selection = {id};
        try (Cursor row = c.query(TABLE, new String[]{"_data","last_modified"}, BY_ID, selection, null, null, null)) {
            if (row == null || !row.moveToFirst()) return null;
            payload = new File(row.getString(0));
            if (!payload.exists() || row.getLong(1) != modified) {
                c.delete(TABLE, BY_ID, selection);
                payload.delete();
                return null;
            }
            if (e > 0) {
                ContentValues values = new ContentValues();
                values.put("accessed_time", System.currentTimeMillis() / 1000);
                c.update(TABLE, values, BY_ID, selection);
            }
        } catch (Throwable failure) { Log.e(TAG, "query cache: ", failure); }
        return payload;
    }

    public void a(long limitBytes) { e = limitBytes; }

    public void a(long totalBytes, long limitBytes) {
        try (Cursor rows = c.query(TABLE, f, null, null, null, null, "accessed_time ASC")) {
            if (rows == null || !rows.moveToFirst()) return;
            ArrayList<String> retired = new ArrayList<>(Math.max(1, rows.getCount()));
            String[] selection = new String[1];
            if (b) c.beginTransactionNonExclusive();
            else c.beginTransaction();
            try {
                do {
                    String path = rows.getString(2);
                    if (path != null) retired.add(path);
                    selection[0] = rows.getString(0);
                    totalBytes -= rows.getLong(1);
                    c.delete(TABLE, BY_ID, selection);
                } while (totalBytes > limitBytes && rows.moveToNext());
                c.setTransactionSuccessful();
            } finally {
                c.endTransaction();
            }
            for (String path : retired) new File(path).delete();
            Log.d(TAG, "delete: " + retired.size() + " caches");
        } catch (Throwable failure) { Log.e(TAG, "trim cache: ", failure); }
    }

    protected void a(SQLiteDatabase database) {
        database.execSQL("CREATE TABLE cache (document_id TEXT UNIQUE,_data TEXT,_size INTEGER,accessed_time INTEGER,last_modified INTEGER);");
        database.execSQL("CREATE INDEX cache_index_id ON cache(document_id);");
    }

    protected void a(SQLiteDatabase database, int previous, int version) {
        Log.w(TAG, "Downgrading from version " + previous + " -> " + version);
        recreate(database);
    }

    protected void b(SQLiteDatabase database, int previous, int version) {
        Log.w(TAG, "Upgrading from version " + previous + " -> " + version);
        recreate(database);
    }

    private void recreate(SQLiteDatabase database) {
        database.execSQL("DROP TABLE IF EXISTS cache");
        a(database);
    }

    public void a(String id, long modified, File payload) {
        long size = payload.length();
        if (e > 0) {
            long total = g() + size;
            if (total > e) a(total, e);
        }
        ContentValues values = new ContentValues(5);
        values.put("document_id", id);
        values.put("_data", payload.getPath());
        values.put("_size", size);
        values.put("accessed_time", System.currentTimeMillis() / 1000);
        values.put("last_modified", modified);
        try { c.replace(TABLE, null, values); }
        catch (Throwable failure) { Log.e(TAG, "update cache: ", failure); }
    }

    public void a(String selection, String[] arguments) {
        try { Log.d(TAG, "delete cache: " + c.delete(TABLE, selection, arguments)); }
        catch (Throwable failure) { Log.e(TAG, "delete cache: ", failure); }
    }

    public boolean a(Context context, File databaseFile, String directory, int version) {
        if (directory != null) {
            d = c(context, directory);
            if (!com.alensw.b.c.b.prepareDirectory(d)) {
                d = new File(context.getCacheDir(), "." + directory);
                com.alensw.b.c.b.prepareDirectory(d);
            }
        }
        if (openDatabase(databaseFile, version)) return true;
        File internal = new File(context.getCacheDir(), databaseFile.getName());
        return !internal.equals(databaseFile) && openDatabase(internal, version);
    }

    private boolean openDatabase(File databaseFile, int version) {
        if (!com.alensw.b.c.b.prepareDirectory(databaseFile.getParentFile())) return false;
        SQLiteDatabase db = null;
        try {
            int flags = SQLiteDatabase.CREATE_IF_NECESSARY;
            if (Build.VERSION.SDK_INT >= 16) flags |= SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING;
            db = SQLiteDatabase.openDatabase(databaseFile.getPath(), null, flags);
            if (Build.VERSION.SDK_INT >= 16) b = db.isWriteAheadLoggingEnabled();
            int previous = db.getVersion();
            if (previous != version) {
                db.beginTransaction();
                try {
                    if (previous == 0) a(db);
                    else if (previous < version) b(db, previous, version);
                    else a(db, previous, version);
                    db.setVersion(version);
                    db.setTransactionSuccessful();
                } finally { db.endTransaction(); }
            }
            c = db;
            a = db.isOpen();
            return true;
        } catch (SQLiteDatabaseCorruptException corrupt) {
            Log.e(TAG, "open corrupt db: ", corrupt);
            b(db);
            a(databaseFile);
        } catch (Throwable failure) {
            Log.e(TAG, "open db: ", failure);
            b(db);
        }
        return false;
    }

    public void c() {
        SQLiteDatabase previous = c;
        c = null;
        a = false;
        b(previous);
    }

    public void c(String id) {
        try { c.delete(TABLE, BY_ID, new String[]{id}); }
        catch (Throwable failure) { Log.e(TAG, "delete cache: ", failure); }
    }

    public boolean d() { return a; }
    public void e() { a(Long.MAX_VALUE, 0); }
    public File f() { return new File(d, Long.toHexString(System.nanoTime() / 1000)); }
    public long g() {
        try (Cursor result = c.rawQuery("SELECT SUM(_size) FROM cache", null)) {
            if (result != null && result.moveToFirst()) return result.getLong(0);
        } catch (Throwable failure) { Log.e(TAG, "query total size: ", failure); }
        return 0;
    }
}
