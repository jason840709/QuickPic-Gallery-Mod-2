package com.alensw.a;
/** Releases the retained picture reference when the shared cache evicts or replaces an entry. */
class ReleasingPictureCache extends com.alensw.b.a.a {
    final com.alensw.a.PictureLoader loader;

    ReleasingPictureCache(com.alensw.a.PictureLoader loader, int capacity) {
        super(capacity);
        this.loader = loader;
    }
    /** Stable eviction callback consumed by the shared native cache owner protocol; keep name/descriptor. */
    @Override
    protected void a(com.alensw.b.a.c removed) {
        releasePicture((com.alensw.b.h.j) removed);
    }

    protected void releasePicture(com.alensw.b.h.j picture) {
        picture.m();
    }
}
