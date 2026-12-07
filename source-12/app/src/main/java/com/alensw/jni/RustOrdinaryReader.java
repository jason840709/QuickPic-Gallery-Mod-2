// SPDX-License-Identifier: MIT
package com.alensw.jni;

import java.util.WeakHashMap;

/** Android frame and message operations for ordinary Rust navigation. */
public final class RustOrdinaryReader {
    private static final boolean OPT_IN = true;
    private static final boolean VERIFY = false;
    private static final WeakHashMap<ReaderMode.Host, Cursor> SESSIONS = new WeakHashMap<>();
    public static final Object STOCK = new Object();

    public interface Navigation {
        ReaderMode.Host ordinaryHost();
        Object ordinaryPreview(int index, boolean forward, boolean load);
        void ordinaryCommit(int index, boolean forward);
    }

    private RustOrdinaryReader() { }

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

    private static final class Cursor {
        final Object folder;
        long handle;

        Cursor(Object folder, long handle) {
            this.folder = folder;
            this.handle = handle;
        }

        void release() {
            long key = handle;
            handle = 0;
            if (key != 0) dispose(key);
        }

        @Override protected void finalize() throws Throwable {
            try {
                release();
            } finally {
                super.finalize();
            }
        }
    }

    private static int decide(Navigation navigation, int event, int direction) {
        if (!OPT_IN || !Library.AVAILABLE) return -1;
        ReaderMode.Host host = navigation.ordinaryHost();
        if (!(host instanceof RustLocalReader.IndexedHost) || !host.readerActive()
                || ReaderMode.enabled(host.readerContext())) return -1;
        Object folder = ((RustLocalReader.IndexedHost) host).readerFolderIdentity();
        if (folder == null) return -1;
        Cursor cursor = SESSIONS.get(host);
        if (cursor == null || cursor.folder != folder) {
            if (cursor != null) close(host);
            long handle = open();
            if (handle == 0) return -1;
            cursor = new Cursor(folder, handle);
            SESSIONS.put(host, cursor);
        }
        return step(cursor.handle, event, host.readerIndex(), host.readerCount(), direction, VERIFY);
    }

    public static int canDrag(Navigation navigation, int direction) {
        return decide(navigation, 0, direction);
    }

    public static Object preview(Navigation navigation, int direction, boolean load) {
        int index = decide(navigation, 1, direction);
        return index < 0 ? STOCK : navigation.ordinaryPreview(index, direction > 0, load);
    }

    public static boolean turn(Navigation navigation, int direction) {
        int index = decide(navigation, 2, direction);
        if (index < 0) return false;
        navigation.ordinaryCommit(index, direction > 0);
        return true;
    }

    public static void close(ReaderMode.Host host) {
        if (!OPT_IN) return;
        Cursor cursor = SESSIONS.remove(host);
        if (cursor != null) cursor.release();
    }

    private static native long open();
    private static native int step(long handle, int event, int current, int count, int direction, boolean record);
    private static native void dispose(long handle);
    private static native long[] counts();
}
