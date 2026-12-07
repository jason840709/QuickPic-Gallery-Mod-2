package com.alensw.b.a;

import com.alensw.jni.RustPictureCache;
import com.alensw.jni.RustThumbnailCache;
import java.util.concurrent.ConcurrentHashMap;

/** In-memory picture and thumbnail cache adapter. Android Bitmap payloads and synchronization remain in Java. */
public class a {
    private volatile int a;
    private final ConcurrentHashMap<Object,c> b;
    private final d c;
    private RustThumbnailCache quickpicThumbnailStorage;
    private RustPictureCache rustPictureStorage;

    public a(int capacity) {
        a = capacity;
        b = new ConcurrentHashMap<>(capacity > 0 ? capacity : 256);
        c = new d(this, null);
    }

    public final int a() {
        if (quickpicThumbnailStorage != null) return quickpicThumbnailStorage.size();
        if (rustPictureStorage != null) return rustPictureStorage.length();
        return b.size();
    }

    public c a(Object key, c entry) {
        if (quickpicThumbnailStorage != null) return quickpicThumbnailStorage.put(key, entry);
        if (rustPictureStorage != null) return (c)rustPictureStorage.put(this, key, entry);
        c previous, released;
        synchronized (c) {
            previous = b.put(key, entry);
            if (previous != null) c.b(previous);
            entry.e = key;
            c.a(entry);
            released = previous;
            if (previous == null && b.size() > a) released = detachEldest();
            if (released != null && released != entry) released.e = null;
        }
        if (released != null) a(released);
        return previous;
    }

    public void a(int limit) {
        if (quickpicThumbnailStorage != null) quickpicThumbnailStorage.setLimit(limit);
        else if (rustPictureStorage != null) rustPictureStorage.setLimit(limit);
        else a = limit;
    }

    protected void a(c removed) {}

    public final boolean a(Object key) {
        if (quickpicThumbnailStorage != null) return quickpicThumbnailStorage.contains(key);
        if (rustPictureStorage != null) return rustPictureStorage.contains(key);
        return b.containsKey(key);
    }

    // Caller holds the access-order list monitor.
    private c detachEldest() {
        c eldest = c.b();
        if (eldest != null) {
            c.b(eldest);
            b.remove(eldest.e);
            eldest.e = null;
        }
        return eldest;
    }

    public c b() {
        if (quickpicThumbnailStorage != null) return quickpicThumbnailStorage.evict();
        if (rustPictureStorage != null) return (c)rustPictureStorage.evict(this);
        c eldest;
        synchronized (c) { eldest = detachEldest(); }
        if (eldest != null) a(eldest);
        return eldest;
    }

    public final c b(Object key) {
        if (quickpicThumbnailStorage != null) return quickpicThumbnailStorage.get(key);
        if (rustPictureStorage != null) return (c)rustPictureStorage.get(key);
        synchronized (c) {
            c entry = b.get(key);
            if (entry != null && c.b(entry)) c.a(entry);
            return entry;
        }
    }

    public void b(int limit) {
        if (quickpicThumbnailStorage != null) {
            quickpicThumbnailStorage.trim(limit);
        } else {
            for (int excess = a() - limit; excess > 0; excess--) {
                if (b() == null) break;
            }
        }
    }

    public c c(Object key) {
        if (quickpicThumbnailStorage != null) return quickpicThumbnailStorage.remove(key);
        if (rustPictureStorage != null) return (c)rustPictureStorage.remove(this, key);
        c removed;
        synchronized (c) {
            removed = b.remove(key);
            if (removed == null) return null;
            c.b(removed);
            removed.e = null;
        }
        a(removed);
        return removed;
    }

    public void c() {
        if (quickpicThumbnailStorage != null) quickpicThumbnailStorage.clear();
        else if (rustPictureStorage != null) rustPictureStorage.empty(this);
        else synchronized (c) {
            b.clear();
            c.a();
        }
    }

    public final com.alensw.b.h.h quickpicAcquireThumbnail(Object key) {
        if (quickpicThumbnailStorage != null) return (com.alensw.b.h.h)quickpicThumbnailStorage.acquire(key);
        synchronized(c) {
            com.alensw.b.h.h frame=(com.alensw.b.h.h)b.get(key);
            if(frame!=null){if(c.b(frame))c.a(frame);frame.l();}
            return frame;
        }
    }

    public final void quickpicThumbnailBudget(int limit, boolean covers) {
        // Original count-limited Java map/list: no deferred read journal or JNI per cache mutation.
        a = limit;
    }

    public final void selectPictureStorage(int limit, boolean covers) {
        rustPictureStorage = RustPictureCache.create(limit, covers);
    }
}
