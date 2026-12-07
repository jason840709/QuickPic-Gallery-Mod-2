package com.alensw.a;

/** Batched SQLite thumbnail writer. */
class ThumbnailDatabaseWriter extends com.alensw.b.k.c {
    final com.alensw.a.ThumbnailDiskCache cache;
    private final android.content.ContentValues values;
    private final String[] selectionArgs;

    ThumbnailDatabaseWriter(com.alensw.a.ThumbnailDiskCache cache) {
        this.cache = cache;
        this.values = new android.content.ContentValues();
        this.selectionArgs = new String[1];
    }

    private int deleteRows(String selection, String[] selectionArgs) {
        try {
            return this.cache.database.delete("thumbs", selection, selectionArgs);
        } catch (Throwable deleteFailure) {
            return -1;
        }
    }

    private boolean applyOperation(com.alensw.a.ThumbnailOperation operation) {
        switch (operation.operationKind) {
            case 1:
                return writeThumbnail(operation);
            case 2:
                return updateModifiedTime(operation);
            case 3:
                this.selectionArgs[0] = operation.path;
                return deleteRows("path=?", this.selectionArgs) > 0;
            case 4:
                this.selectionArgs[0] = com.alensw.b.l.b.e(operation.path) + '%';
                return deleteRows("path LIKE ?", this.selectionArgs) > 0;
            case 5:
                return deleteRows(null, null) > 0;
            default:
                return false;
        }
    }

    private boolean writeThumbnail(com.alensw.a.ThumbnailOperation operation) {
        this.values.put("path", operation.path);
        if (operation.modifiedSeconds == 0 && operation.path.startsWith("/")) {
            operation.modifiedSeconds = com.alensw.jni.JniUtils.fuGetFileTime(operation.path);
        }
        this.values.put("modified", Long.valueOf(operation.modifiedSeconds));
        if (operation.thumbnailBytes != null) {
            this.values.put("thumb", operation.thumbnailBytes);
        }
        try {
            return this.cache.database.replace("thumbs", null, this.values) != -1;
        } catch (Throwable ignored) {
            return false;
        } finally {
            this.values.clear();
        }
    }

    private boolean updateModifiedTime(com.alensw.a.ThumbnailOperation operation) {
        if (operation.modifiedSeconds == 0 && operation.path.startsWith("/")) {
            operation.modifiedSeconds = com.alensw.jni.JniUtils.fuGetFileTime(operation.path);
        }
        this.values.put("modified", Long.valueOf(operation.modifiedSeconds));
        try {
            return this.cache.database.update("thumbs", this.values, new StringBuilder().append("path=\"").append(operation.path).append("\"").append(" AND ").append("modified").append(" != ").append(operation.modifiedSeconds).toString(), null) > 0;
        } catch (Throwable updateFailure) {
        } finally {
            this.values.clear();
        }
        return false;
    }

    @Override
    @android.annotation.TargetApi(11)
    public void run() {
        android.os.Process.setThreadPriority(7);
        boolean available = this.cache.ensureDatabaseOpen(false);
        final ThumbnailOperationQueue queue = this.cache.pendingOperations;
        while (!a(0)) {
            synchronized (queue) {
                int pending = queue.size();
                if (pending < 16) {
                    try {
                        if (pending == 0) queue.wait();
                        else queue.wait(3000L);
                        if (queue.size() == 0) continue;
                    } catch (Throwable ignored) {
                        // Interruption also wakes the writer during shutdown.
                    }
                }
            }
            if (!available) {
                // Even an in-memory DB can fail under extreme resource pressure.
                // Drop optional writes instead of busy-looping on a null database.
                for (int index = 0; index < 16; index++) queue.takeOldest();
                continue;
            }
            try {
                android.database.sqlite.SQLiteDatabase database = this.cache.database;
                if (this.cache.writeAheadLoggingEnabled) database.beginTransactionNonExclusive();
                else database.beginTransaction();
                try {
                    int successful = 0;
                    for (int index = 0; index < 16; index++) {
                        ThumbnailOperation operation = queue.takeOldest();
                        if (operation != null && applyOperation(operation)) successful++;
                    }
                    if (successful > 0) database.setTransactionSuccessful();
                } finally {
                    database.endTransaction();
                }
            } catch (Throwable ignored) {
                // Preserve the existing best-effort writer on storage failure.
            }
        }
        this.cache.closeDatabase();
    }
}
