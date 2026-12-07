package com.b.a;

import android.content.res.Resources;
import android.graphics.Picture;
import android.graphics.RectF;
import java.lang.ref.SoftReference;
import java.util.concurrent.ConcurrentHashMap;

/** A parsed Picture and the resource cache that keeps menu SVG inflation inexpensive. */
public class b {
    private static final ConcurrentHashMap<Integer, SoftReference<b>> CACHE = new ConcurrentHashMap<>(64);
    private final Picture picture;
    private final RectF originalBounds;
    private RectF drawingBounds;
    private int tint;

    b(Picture picture, RectF bounds) { this.picture = picture; this.originalBounds = bounds; }

    public static l a(Resources res, int id) { return b(res, id).a(); }
    public static l a(Resources res, int id, int tint) { return b(res, id, tint).a(); }
    public static l a(Resources res, int id, int tint, int size) { return b(res, id, tint).a(size); }

    private static b cached(int id) {
        SoftReference<b> value = CACHE.get(id);
        return value == null ? null : value.get();
    }

    public static b b(Resources res, int id) {
        b value = cached(id);
        if (value == null) {
            value = d.a(res, id);
            CACHE.put(id, new SoftReference<>(value));
        }
        return value;
    }

    public static b b(Resources res, int id, int tint) {
        b value = cached(id);
        if (value == null || value.tint != tint) {
            value = d.a(res, id, tint);
            value.tint = tint;
            CACHE.put(id, new SoftReference<>(value));
        }
        return value;
    }

    public l a() { return new l(picture, -1, -1); }
    public l a(int size) { return new l(picture, size, size); }
    void a(RectF bounds) { drawingBounds = bounds; }
}
