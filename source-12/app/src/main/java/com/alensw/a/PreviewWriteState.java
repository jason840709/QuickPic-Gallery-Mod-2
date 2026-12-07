package com.alensw.a;
/** Tracks an active preview write for a URI so decode requests can avoid reading a cache file still being produced. */
class PreviewWriteState {
    boolean writing;
    final com.alensw.a.PictureLoader loader;

    private PreviewWriteState(com.alensw.a.PictureLoader loader) {
        this.loader = loader;
    }

    PreviewWriteState(com.alensw.a.PictureLoader loader, com.alensw.a.ReleasingPictureCache unusedConstructorMarker) {
        this(loader);
    }
}
