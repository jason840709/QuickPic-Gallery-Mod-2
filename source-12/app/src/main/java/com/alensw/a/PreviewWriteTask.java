package com.alensw.a;
/** Encodes cached pictures for preview storage, optionally queues URI thumbnails and handles pending-write completion and cancellation; normal completion releases its acquired picture. */
class PreviewWriteTask implements com.alensw.b.k.k {
    final android.net.Uri sourceUri;
    final com.alensw.a.PreviewWriteState writeState;
    final String sourcePath;
    final long modifiedSeconds;
    final com.alensw.a.PictureLoader loader;

    PreviewWriteTask(com.alensw.a.PictureLoader loader, android.net.Uri uri, com.alensw.a.PreviewWriteState writeState, String sourcePath, long modifiedSeconds) {
        this.loader = loader;
        this.sourceUri = uri;
        this.writeState = writeState;
        this.sourcePath = sourcePath;
        this.modifiedSeconds = modifiedSeconds;
    }

    @Override
    public void onTaskCancelled() {
        this.loader.pendingPreviewWrites.remove(this.sourceUri);
    }

    @Override
    public void onTaskDone() {
        this.loader.pendingPreviewWrites.remove(this.sourceUri);
    }

    public Void writePreview() {
        com.alensw.b.h.j picture = this.loader.acquireCachedPicture(this.sourceUri);
        if (picture == null) {
            return null;
        }
        boolean encodable = picture.j();
        if (encodable && !this.loader.isPreviewWriteActive(this.sourceUri)) {
            this.writeState.writing = true;
            java.io.File previewFile = this.loader.previewDiskCache.f();
            if (com.alensw.a.PictureLoader.encodePreviewFile(previewFile.getPath(), picture)) {
                this.loader.previewDiskCache.a(this.sourcePath != null ? "file://" + this.sourcePath : this.sourceUri.toString(), this.modifiedSeconds, previewFile);
            }
            this.writeState.writing = false;
        }
        if (encodable && this.sourcePath == null) {
            com.alensw.a.ThumbnailDiskCache thumbnailCache = io.github.jason840709.quickpic.QuickApp.r;
            com.alensw.b.h.h thumbnail = picture.a(thumbnailCache.thumbnailWidth, thumbnailCache.thumbnailHeight, thumbnailCache.cropThumbnails, com.alensw.a.ThumbnailDiskCache.THUMBNAIL_CONFIG);
            if (thumbnail != null) {
                thumbnailCache.enqueueThumbnail(this.sourceUri.toString(), this.modifiedSeconds, thumbnail);
                thumbnail.m();
            }
        }
        picture.m();
        return null;
    }

    @Override
    public Object call() {
        return writePreview();
    }
}
