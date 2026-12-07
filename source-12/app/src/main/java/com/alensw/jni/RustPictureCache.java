// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.net.Uri;

/** Owns a handle to one image-loader cache. Rust stores keys, entries and use order. */
public final class RustPictureCache {
    private static final boolean OPT_IN = true;
    private final long handle;

    private RustPictureCache(long handle) {
        this.handle = handle;
    }

    public static RustPictureCache create(int limit, boolean frames) {
        if (!OPT_IN || !Library.AVAILABLE) return null;
        long handle = open(limit, frames);
        return handle == 0 ? null : new RustPictureCache(handle);
    }

    private static final class Library {
        static final boolean AVAILABLE = load();

        private static boolean load() {
            try {
                System.loadLibrary("rust_quickpic");
                return true;
            } catch (LinkageError unavailable) {
                return false;
            }
        }
    }

    public Object get(Object uri) {
        return lookup(handle, key(uri), true);
    }

    public boolean contains(Object uri) {
        return lookup(handle, key(uri), false) != null;
    }

    public Object put(Object owner, Object uri, Object value) {
        if (value == null) throw new NullPointerException("Image cache value");
        return insert(handle, owner, key(uri), value);
    }

    public Object remove(Object owner, Object uri) {
        return removeEntry(handle, owner, key(uri));
    }

    public Object evict(Object owner) {
        return removeEntry(handle, owner, null);
    }

    public void empty(Object owner) {
        clear(handle, owner);
    }

    public int length() {
        return size(handle);
    }

    public void setLimit(int value) {
        limit(handle, value);
    }

    private long[] snapshotCounts() {
        return counts(handle);
    }

    private static String key(Object uri) {
        return ((Uri)uri).toString();
    }

    @Override protected void finalize() throws Throwable {
        try {
            dispose(handle);
        } finally {
            super.finalize();
        }
    }

    private static native long open(int limit, boolean frames);
    private static native Object lookup(long handle, String key, boolean touch);
    private static native Object insert(long handle, Object owner, String key, Object value);
    private static native Object removeEntry(long handle, Object owner, String key);
    private static native void clear(long handle, Object owner);
    private static native int size(long handle);
    private static native void limit(long handle, int value);
    private static native void dispose(long handle);
    private static native long[] counts(long handle);
}
