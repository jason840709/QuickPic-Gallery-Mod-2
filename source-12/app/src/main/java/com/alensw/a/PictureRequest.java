package com.alensw.a;
/** Wraps a decode task in a Future and returns retained cached or provisional frames while exposing URI and cancellation matching. */
public class PictureRequest extends com.alensw.b.k.d {
    final com.alensw.a.PictureLoader loader;
    private com.alensw.a.PictureDecodeTask decodeTask;

    public PictureRequest(com.alensw.a.PictureLoader loader, com.alensw.a.PictureDecodeTask decodeTask) {
        super(decodeTask);
        this.loader = loader;
        this.decodeTask = decodeTask;
    }

    public com.alensw.b.h.j acquirePicture() {
        com.alensw.b.h.j cachedPicture = isDone() ? this.loader.acquireCachedPicture(this.decodeTask.sourceFile.i()) : null;
        if (cachedPicture != null) {
            return cachedPicture;
        }
        com.alensw.b.h.j preview = (com.alensw.b.h.j) this.decodeTask.previewReference.get();
        if (preview != null) {
            return preview.c();
        }
        return null;
    }

    public final boolean matchesUri(android.net.Uri uri) {
        android.net.Uri sourceUri = this.decodeTask.sourceFile.i();
        return uri == sourceUri || uri.equals(sourceUri);
    }

    public final boolean isActiveForUri(android.net.Uri uri) {
        return !isCancelled() && matchesUri(uri);
    }

    @Override
    public String toString() {
        return this.decodeTask.toString();
    }
}
