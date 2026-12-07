// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.os.Handler;
import android.os.Looper;
import java.util.concurrent.Future;

/** Thin platform boundary. Rust owns logical scalar state; Java retains its original GC anchors and callbacks.
 * One native call handles an entire event; no native timer, queue or global Host.
 * The pinned original bodies remain the fallback before a transaction starts.
 */
public final class RustReader {
    private RustReader() { }
    private static final boolean PRODUCT_ACTIVATION = false;
    private static volatile int backend; // 0 undecided, 1 native, -1 original
    public static boolean selected() { return backend == 1; }
    /** Called only after the original entry-specific ready/type/image prefix. */
    public static synchronized boolean activate() {
        if (backend != 0) return backend == 1;
        // The experimental controller is disabled in this product profile.
        // Keep its JNI signatures for the historical validation contract.
        if (!PRODUCT_ACTIVATION) return false;
        try {
            System.loadLibrary("rust_quickpic");
            nativePrepare();
            backend = 1;
        } catch (LinkageError unavailable) { backend = -1; }
        return backend == 1;
    }
    public static boolean beforeDisplay(ReaderMode.Host host, Object picture) { return dispatch(1,host,picture,0); }
    public static boolean turn(ReaderMode.Host host, int direction) { return dispatch(2,host,null,direction); }
    public static void resume(ReaderMode.Host host) { dispatch(3,host,null,0); }
    public static void reloadTarget(ReaderMode.Host host, int index) { dispatch(4,host,null,index); }
    public static void cancel(ReaderMode.Host host) { dispatch(5,host,null,0); }
    public static void commitSlide(ReaderMode.Host host, Object picture, int index) { dispatch(6,host,picture,index); }
    public static void slideReceived(ReaderMode.Host host) { dispatch(7,host,null,0); }
    public static void watchSlide(ReaderMode.Host host, Future<?> future) { dispatch(8,host,future,0); }
    /** Original callback keeps its what/instanceof prefix; keep release finally in Java.
     * Every retained message30 frame is released once, including stale/throwing.
     */
    public static boolean message(Object pending, ReaderMode.Frame frame) {
        try { dispatch(9,pending,frame,0); }
        finally { frame.readerRelease(); }
        return true;
    }
    public static void pendingRun(Object pending) { dispatch(10,pending,null,0); }
    public static void watchRun(Object watch) { dispatch(11,watch,null,0); }
    // Preserve Java allocation/Looper argument evaluation order for this effect.
    private static Handler newHandler() { return new Handler(Looper.getMainLooper()); }
    // Private internal-candidate observation: read native logical state, never stale Java scalars.
    private static native long ownerRead(Object owner,int field);
    private static native int ownerSweep();
    private static native int ownerCount();
    private static native void nativePrepare();
    private static native boolean dispatch(int event, Object receiver, Object argument, int index);
}
