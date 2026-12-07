package com.alensw.b.i;

import android.graphics.Bitmap;

/** Pool for the fixed bitmap size used by the caller. */
public class a extends c<Bitmap> {
    private final int width;
    private final int height;
    private final Bitmap.Config config;

    public a(int capacity, int width, int height, Bitmap.Config config) {
        super(capacity);
        this.width = width;
        this.height = height;
        this.config = config;
    }

    public Bitmap a(int requestedWidth, int requestedHeight, Bitmap.Config requestedConfig) {
        Bitmap cached = null;
        if (requestedWidth == width && requestedHeight == height && requestedConfig == config) {
            synchronized (this) { cached = super.a(); }
        }
        return cached != null ? cached : com.alensw.b.h.b.a(width, height, config);
    }

    @Override protected void a(Bitmap discarded) { discarded.recycle(); }

    @Override public void b(Bitmap bitmap) {
        if (bitmap == null || bitmap.isRecycled()) return;
        if (bitmap.getWidth() != width || bitmap.getHeight() != height) bitmap.recycle();
        else synchronized (this) { super.b(bitmap); }
    }
}
