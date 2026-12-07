package com.alensw.a;

/** Per-path thumbnail cache operation. */
class ThumbnailOperation extends com.alensw.b.a.c {
    public int operationKind;
    public long modifiedSeconds;
    public byte[] thumbnailBytes;
    public String path;

    public ThumbnailOperation(String path, int operationKind, long modifiedSeconds, byte[] thumbnailBytes) {
        this.operationKind = operationKind;
        this.modifiedSeconds = modifiedSeconds;
        this.thumbnailBytes = thumbnailBytes;
        this.path = path;
    }
}
