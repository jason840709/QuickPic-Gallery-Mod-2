package com.alensw.a;

/** Pending thumbnail write and invalidation queue. */
class ThumbnailOperationQueue {
    private com.alensw.b.a.a operations;

    ThumbnailOperationQueue() {
        this.operations = new com.alensw.b.a.a(128);
    }

    public int size() {
        return this.operations.a();
    }

    public void enqueue(String path, int operationKind, long modifiedSeconds, byte[] thumbnailBytes) {
        switch (operationKind) {
            case 1:
                com.alensw.a.ThumbnailOperation pendingWrite = (com.alensw.a.ThumbnailOperation) this.operations.b(path);
                if (pendingWrite != null) {
                    pendingWrite.operationKind = operationKind;
                    pendingWrite.thumbnailBytes = thumbnailBytes;
                    return;
                }
                break;
            case 2:
                com.alensw.a.ThumbnailOperation pendingUpdate = (com.alensw.a.ThumbnailOperation) this.operations.b(path);
                if (pendingUpdate != null) {
                    if (pendingUpdate.operationKind != 1) {
                        pendingUpdate.operationKind = operationKind;
                    }
                    pendingUpdate.modifiedSeconds = modifiedSeconds;
                    return;
                }
                break;
            case 3:
                this.operations.c(path);
                break;
            case 5:
                this.operations.c();
                break;
        }
        this.operations.a(path, new com.alensw.a.ThumbnailOperation(path, operationKind, modifiedSeconds, thumbnailBytes));
        synchronized (this) {
            notify();
        }
    }

    public byte[] getPendingThumbnail(String path) {
        com.alensw.a.ThumbnailOperation operation = (com.alensw.a.ThumbnailOperation) this.operations.b(path);
        if (operation != null) {
            return operation.thumbnailBytes != null ? operation.thumbnailBytes : com.alensw.a.ThumbnailDiskCache.PENDING_CACHE_MISS;
        }
        return null;
    }

    public com.alensw.a.ThumbnailOperation takeOldest() {
        return (com.alensw.a.ThumbnailOperation) this.operations.b();
    }
}
