// SPDX-License-Identifier: MIT
package com.alensw.jni;

import java.util.Random;
import java.util.WeakHashMap;

/** The host exposes the live album and owns the Android handler and decoder. */
public final class RustSlideshow {
    private static final int FALLBACK = Integer.MIN_VALUE;
    private static final boolean OPT_IN = true;
    private static final WeakHashMap<ReaderMode.Host, Deck> DECKS = new WeakHashMap<>();

    private RustSlideshow() {}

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

    private static final class Deck {
        long handle;

        Deck() { handle = open(new Random().nextLong()); }

        synchronized void release() {
            if (handle != 0) {
                close(handle);
                handle = 0;
            }
        }

        @Override protected void finalize() throws Throwable {
            try { release(); } finally { super.finalize(); }
        }
    }

    public static boolean enabled() { return OPT_IN && Library.AVAILABLE; }

    public static int next(ReaderMode.Host host, int previous, boolean advance, boolean shuffle) {
        if (!enabled()) return FALLBACK;
        int count = host.readerCount();
        if (count <= 0) return FALLBACK;
        int current = host.readerIndex();
        if (!shuffle) return ordered(count, current, previous, advance);
        Deck deck = DECKS.get(host);
        if (deck == null) {
            deck = new Deck();
            if (deck.handle == 0) return FALLBACK;
            DECKS.put(host, deck);
        }
        return take(deck.handle, count, current, previous);
    }

    public static void reset(ReaderMode.Host host) {
        if (!OPT_IN) return;
        Deck old = DECKS.remove(host);
        if (old != null) old.release();
    }

    public static long delay(long interval, long elapsed) {
        return enabled() ? remaining(interval, elapsed) : Math.max(50L, interval - elapsed);
    }

    private static native long open(long seed);
    private static native int ordered(int count, int current, int previous, boolean advance);
    private static native int take(long handle, int count, int current, int previous);
    private static native long remaining(long interval, long elapsed);
    private static native void close(long handle);
}
