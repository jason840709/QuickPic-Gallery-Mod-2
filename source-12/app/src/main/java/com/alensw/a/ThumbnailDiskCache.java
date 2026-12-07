package com.alensw.a;

/** Stores encoded thumbnails and modification times in SQLite, with pending mutations consumed by its writer; Android owns image decoding and database lifetime. */
public class ThumbnailDiskCache {
    public static final android.graphics.Bitmap.Config THUMBNAIL_CONFIG = android.graphics.Bitmap.Config.RGB_565;
    private static final String[] THUMBNAIL_COLUMNS = {"thumb", "modified"};
     static final byte[] PENDING_CACHE_MISS = new byte[1];
    public boolean cropThumbnails;
    public final int memoryThumbnailLimit;
    public final int thumbnailWidth;
    public final int thumbnailHeight;
    public final int albumCoverWidth;
    public final int albumCoverHeight;
    private final android.content.Context context;
    private final int decodeMinimumWidth;
    private final String legacyDatabaseName;
    private boolean databaseOpened;
     boolean writeAheadLoggingEnabled;
     android.database.sqlite.SQLiteDatabase database;
    private com.alensw.a.ThumbnailDatabaseWriter writer;
     final com.alensw.a.ThumbnailOperationQueue pendingOperations = new com.alensw.a.ThumbnailOperationQueue();

    public ThumbnailDiskCache(android.content.Context context) {
        this.context = context;
        this.cropThumbnails = android.preference.PreferenceManager.getDefaultSharedPreferences(context).getBoolean("crop_thumbnail", true);
        android.util.DisplayMetrics metrics = context.getResources().getDisplayMetrics();
        float density = metrics.density;
        float layoutWidth = Math.max(Math.min(metrics.widthPixels, metrics.heightPixels), io.github.jason840709.quickpic.QuickApp.h * density);
        int preferredThumbnailWidth = (int) (144.0f * density);
        int columns = Math.max((int) (layoutWidth / preferredThumbnailWidth), 3);
        int spacing = ((int) (2.0f * density)) * (1 << Math.round(io.github.jason840709.quickpic.QuickApp.h / 400.0f));
        if (io.github.jason840709.quickpic.QuickApp.h == 400 && density > 1.0f) {
            columns++;
        }
        int cellHeight = (int) (((layoutWidth - spacing) / columns) - spacing);
        int cellWidth = (cellHeight & 1) == 1 ? cellHeight - 1 : cellHeight;
        cellHeight = (cellHeight & 1) == 1 ? cellHeight - 1 : cellHeight;
        this.legacyDatabaseName = "thumb_" + Integer.toString(cellWidth * cellHeight) + ".db";
        if (density >= 2.0f) {
            columns = Math.max((int) (layoutWidth / preferredThumbnailWidth), 3);
            spacing = Math.round(2.0f * density * (io.github.jason840709.quickpic.QuickApp.h / 320));
            if (io.github.jason840709.quickpic.QuickApp.h == 400 && density > 1.0f) {
                columns++;
            }
            cellHeight = (int) (((layoutWidth - spacing) / columns) - spacing);
            cellWidth = (cellHeight & 1) == 1 ? cellHeight - 1 : cellHeight;
            if ((cellHeight & 1) == 1) {
                cellHeight--;
            }
        }
        this.thumbnailWidth = cellWidth;
        this.thumbnailHeight = cellHeight;
        this.decodeMinimumWidth = Math.max(this.thumbnailWidth, 120);
        int coverCellHeight = (int) (((layoutWidth - spacing) / Math.round((3.0f * columns) / 4.0f)) - spacing);
        int coverCellWidth = (coverCellHeight & 1) == 1 ? coverCellHeight - 1 : coverCellHeight;
        coverCellHeight = (coverCellHeight & 1) == 1 ? coverCellHeight - 1 : coverCellHeight;
        this.albumCoverWidth = coverCellWidth;
        this.albumCoverHeight = coverCellHeight;
        this.memoryThumbnailLimit = Math.min(Math.round((((float) metrics.widthPixels * metrics.heightPixels) / (this.thumbnailWidth + spacing)) / (spacing + this.thumbnailHeight)) * 10, ((com.alensw.b.h.b.b * 1024000) / 4) / ((THUMBNAIL_CONFIG == android.graphics.Bitmap.Config.ARGB_8888 ? 4 : 2) * (this.thumbnailWidth * this.thumbnailHeight)));
    }

    

    private void createSchema(android.database.sqlite.SQLiteDatabase database) throws android.database.SQLException {
        database.execSQL("CREATE TABLE thumbs (path TEXT PRIMARY KEY,thumb BLOB,modified INTEGER);");
    }

    private void recreateSchema(android.database.sqlite.SQLiteDatabase database, int oldVersion, int newVersion) throws android.database.SQLException {
        database.execSQL("DROP TABLE IF EXISTS thumbs");
        createSchema(database);
    }

    @android.annotation.TargetApi(16)
    private boolean openDatabase(android.content.Context context, boolean readOnly) {
        String name = "thumb_" + Integer.toString(this.thumbnailWidth * this.thumbnailHeight) + ".db";
        java.io.File preferred = com.alensw.b.c.b.b(context, name);
        java.io.File internal = new java.io.File(context.getCacheDir(), name);
        java.io.File[] candidates = preferred.equals(internal)
                ? new java.io.File[]{internal} : new java.io.File[]{preferred, internal};
        for (java.io.File file : candidates) {
            if (!com.alensw.b.c.b.prepareDirectory(file.getParentFile())) continue;
            java.io.File legacy = new java.io.File(file.getParentFile(), this.legacyDatabaseName);
            if (!file.exists() && !name.equals(this.legacyDatabaseName) && legacy.exists()) {
                legacy.renameTo(file);
            }
            // A cold cache miss is normal; do not ask SQLite to open a missing read-only DB.
            if (readOnly && !file.isFile()) continue;
            android.database.sqlite.SQLiteDatabase opened = null;
            try {
                int flags = readOnly ? android.database.sqlite.SQLiteDatabase.OPEN_READONLY
                        : android.database.sqlite.SQLiteDatabase.CREATE_IF_NECESSARY;
                if (!readOnly && android.os.Build.VERSION.SDK_INT >= 16) {
                    flags |= android.database.sqlite.SQLiteDatabase.ENABLE_WRITE_AHEAD_LOGGING;
                }
                opened = android.database.sqlite.SQLiteDatabase.openDatabase(file.getPath(), null, flags);
                if (readOnly && opened.getVersion() != 4) {
                    com.alensw.b.a.f.b(opened);
                    continue;
                }
                initializeDatabase(opened, readOnly);
                return true;
            } catch (android.database.sqlite.SQLiteDatabaseCorruptException corrupt) {
                com.alensw.b.a.f.b(opened);
                if (!readOnly) com.alensw.b.a.f.a(file);
            } catch (RuntimeException unavailable) {
                com.alensw.b.a.f.b(opened);
            }
        }
        if (readOnly) return false;
        // The thumbnail cache is optional. A private-storage outage must not
        // block decoding, show a raw storage dialog, or leave the writer spinning.
        android.database.sqlite.SQLiteDatabase memory = null;
        try {
            memory = android.database.sqlite.SQLiteDatabase.create(null);
            // A long session must not retain every encoded thumbnail in native
            // RAM. Full-cache writes remain optional; decoding and the bitmap
            // LRU continue normally when SQLite refuses further inserts.
            memory.setMaximumSize(8L * 1024 * 1024);
            initializeDatabase(memory, false);
            android.util.Log.w("ThumbnailDiskCache", "Disk cache unavailable; using memory cache");
            return true;
        } catch (RuntimeException unavailable) {
            com.alensw.b.a.f.b(memory);
            return false;
        }
    }

    private void initializeDatabase(android.database.sqlite.SQLiteDatabase opened, boolean readOnly) {
        if (!readOnly) {
            int version = opened.getVersion();
            if (version != 4) {
                opened.beginTransaction();
                try {
                    if (version == 0) createSchema(opened);
                    else recreateSchema(opened, version, 4);
                    opened.setVersion(4);
                    opened.setTransactionSuccessful();
                } finally { opened.endTransaction(); }
            }
        }
        this.writeAheadLoggingEnabled = android.os.Build.VERSION.SDK_INT >= 16
                && opened.isWriteAheadLoggingEnabled();
        this.database = opened;
        this.databaseOpened = true;
    }

    synchronized boolean ensureDatabaseOpen(boolean readOnly) {
        if (this.databaseOpened && this.database != null && this.database.isOpen()) {
            if (readOnly || !this.database.isReadOnly()) return true;
            closeDatabase();
        }
        return openDatabase(this.context, readOnly);
    }

    public android.graphics.Bitmap decodeThumbnailBitmap(com.alensw.b.c.f source, com.alensw.b.h.a options) {
        com.alensw.b.h.c exifSession = com.alensw.b.h.c.a(source, true);
        if (exifSession != null) {
            android.graphics.Bitmap embeddedThumbnail = com.alensw.b.h.b.a(exifSession, 196608, options);
            if (embeddedThumbnail != null) {
                exifSession.a();
                return embeddedThumbnail;
            }
            long packedDimensions = exifSession.e();
            options.outWidth = (int) (packedDimensions & 2147483647L);
            options.outHeight = (int) ((packedDimensions >> 32) & 2147483647L);
            options.b = exifSession.d();
            options.c = exifSession.f();
            options.d = exifSession.c();
            exifSession.a();
        }
        if ((options.outWidth <= 0 || options.outHeight <= 0) && !options.mCancel) {
            com.alensw.b.h.b.b(source, options);
        }
        if (options.outWidth <= 0 || options.outHeight <= 0 || options.mCancel) {
            return null;
        }
        return com.alensw.b.h.b.a(source, this.cropThumbnails, this.decodeMinimumWidth, options);
    }

    public com.alensw.b.h.h acquireThumbnail(android.net.Uri uri, long modifiedSeconds, com.alensw.b.h.a options) {
        return acquireThumbnail(com.alensw.b.c.f.a(uri) ? uri.getPath() : uri.toString(), modifiedSeconds, options);
    }

    public com.alensw.b.h.h decodeThumbnail(com.alensw.b.c.f source, char mediaKind, int targetWidth, int targetHeight, long modifiedSeconds, com.alensw.b.h.a options) {
        android.graphics.Bitmap decodedBitmap;
        android.graphics.Bitmap bitmap;
        boolean placeholder;
        com.alensw.b.h.h resizedThumbnail;
        android.graphics.Bitmap placeholderBitmap;
        if (mediaKind == 'I') {
            decodedBitmap = decodeThumbnailBitmap(source, options);
        } else {
            decodedBitmap = (mediaKind == 'D' || mediaKind == 0) ? decodeThumbnailBitmap(source, options) : null;
            if (decodedBitmap == null) {
                decodedBitmap = com.alensw.b.h.b.a(source);
            }
        }
        if (decodedBitmap == null) {
            if (options.mCancel || (placeholderBitmap = com.alensw.b.h.b.a(1, 1, android.graphics.Bitmap.Config.ARGB_8888)) == null) return null;
            placeholderBitmap.eraseColor(-2139062144);
            bitmap = placeholderBitmap;
            placeholder = true;
        } else {
            bitmap = decodedBitmap;
            placeholder = false;
        }
        boolean resizeRequested = targetWidth > 0 && targetHeight > 0;
        android.net.Uri sourceUri = source.g();
        String path = source.a() ? sourceUri.getPath() : sourceUri.toString();
        com.alensw.b.h.h decodedThumbnail = new com.alensw.b.h.h(bitmap, options.b, options.c);
        decodedThumbnail.b.e = com.alensw.b.h.j.a(path);
        if (!resizeRequested || placeholder || (decodedThumbnail.b.d == 0 && bitmap.getWidth() == targetWidth && bitmap.getHeight() == targetHeight && bitmap.getConfig() == THUMBNAIL_CONFIG)) {
            resizedThumbnail = decodedThumbnail;
        } else {
            resizedThumbnail = decodedThumbnail.a(targetWidth, targetHeight, this.cropThumbnails, THUMBNAIL_CONFIG);
            if (resizedThumbnail == null) {
                return null;
            }
            decodedThumbnail.m();
        }
        if (resizedThumbnail == null || modifiedSeconds == 0) {
            return resizedThumbnail;
        }
        if (placeholder && mediaKind != 'V') {
            return resizedThumbnail;
        }
        enqueueThumbnail(path, modifiedSeconds, resizedThumbnail);
        return resizedThumbnail;
    }
    /** Checks pending operations before SQLite, validates cached modification time and returns null for a miss, stale entry or cancelled decode. */
    public com.alensw.b.h.h acquireThumbnail(String path, long modified, com.alensw.b.h.a options) {
        byte[] encoded = this.pendingOperations.getPendingThumbnail(path);
        if (encoded == PENDING_CACHE_MISS) return null;
        if (encoded == null && ensureDatabaseOpen(true) && !options.mCancel) {
            try (android.database.Cursor rows = this.database.query("thumbs", THUMBNAIL_COLUMNS, "path=?",
                    new String[]{path}, null, null, null)) {
                if (rows != null && rows.moveToFirst()) {
                    long cachedModified = rows.getLong(1);
                    if (cachedModified == 0 || modified == 0 || com.alensw.b.a.f.a(cachedModified, modified, 1)) {
                        encoded = rows.getBlob(0);
                    }
                }
            } catch (Throwable ignored) {
                // Read races and an unavailable cache fall through to original decoding.
            }
        }
        return encoded != null && !options.mCancel ? com.alensw.b.h.h.a(encoded, options) : null;
    }

    public void closeDatabase() {
        android.database.sqlite.SQLiteDatabase currentDatabase = this.database;
        this.database = null;
        this.databaseOpened = false;
        com.alensw.b.a.f.b(currentDatabase);
    }

    public void invalidatePath(String path) {
        this.pendingOperations.enqueue(path, 3, 0L, null);
    }

    public void updateModifiedTime(String path, long modifiedSeconds) {
        this.pendingOperations.enqueue(path, 2, modifiedSeconds, null);
    }
    /** Encodes the existing thumbnail as JPEG at quality 75 and queues its bytes and modification time for the database writer. */
    public void enqueueThumbnail(String path, long modifiedSeconds, com.alensw.b.h.h thumbnail) {
        byte[] encodedThumbnail = thumbnail.a(android.graphics.Bitmap.CompressFormat.JPEG, 75);
        if (encodedThumbnail != null) {
            this.pendingOperations.enqueue(path, 1, modifiedSeconds, encodedThumbnail);
        }
    }

    public void invalidateAll() {
        this.pendingOperations.enqueue("*", 5, 0L, null);
    }

    public void invalidateDirectory(String directory) {
        this.pendingOperations.enqueue(directory, 4, 0L, null);
    }

    public void startWriter() {
        if (this.writer == null) {
            this.writer = new com.alensw.a.ThumbnailDatabaseWriter(this);
        }
        this.writer.start();
    }
    /** Requests writer shutdown only when the pending-operation queue is empty, then detaches that writer from the cache. */
    public void stopWriterWhenIdle() {
        if (this.pendingOperations.size() != 0 || this.writer == null) {
            return;
        }
        this.writer.a(this.pendingOperations);
        this.writer = null;
    }

    public void quickpicTimedForget(String path) {
        com.alensw.jni.DeleteTiming.beginCache();
        try {
            invalidatePath(path);
        } finally {
            com.alensw.jni.DeleteTiming.endCache();
        }
    }
}
