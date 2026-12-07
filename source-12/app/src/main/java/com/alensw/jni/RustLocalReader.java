// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.widget.Toast;
import com.alensw.a.e;
import com.alensw.bean.CommonFolder;
import java.lang.ref.WeakReference;
import java.util.WeakHashMap;
import java.util.concurrent.Future;

/** Android sources and frames for manual turns owned by the Rust reader. */
public final class RustLocalReader {
    private static final boolean OPT_IN = true;
    private static final boolean OPT_IN_PREFETCH = true;
    private static final boolean VERIFY_PREFETCH = false;
    private static final WeakHashMap<IndexedHost, Session> SESSIONS = new WeakHashMap<>();
    public interface IndexedHost extends ReaderMode.Host {
        Object readerFolderIdentity();
    }

    public interface PrefetchHost extends ReaderMode.Host {
        Object prefetchItem(int index);
        Uri prefetchUri(Object item);
        int localPrefetchSlot(Uri uri);
        void cancelLocalPrefetch();
        boolean localPrefetchCached(Uri uri);
        void submitPrefetchItem(Object item, int index);
    }

    public interface ProviderHost extends IndexedHost, PrefetchHost { }

    public interface LocalHost extends IndexedHost, PrefetchHost {
        e localFolder();
        Future<?> decodeLocal(Uri uri, Handler callback);
    }

    private RustLocalReader() { }

    public static boolean enabled() {
        return OPT_IN && Library.AVAILABLE;
    }

    private static final class Library {
        static final boolean AVAILABLE = load();

        private static boolean load() {
            try {
                System.loadLibrary("rust_quickpic");
                return true;
            } catch (LinkageError e) {
                return false;
            }
        }
    }

    public static boolean prefetch(ReaderMode.Host target, int index, boolean forward) {
        if (!OPT_IN_PREFETCH || !Library.AVAILABLE || !(target instanceof PrefetchHost)) return false;
        PrefetchHost host = (PrefetchHost) target;
        return runPrefetch(host, index, host.readerCount(), forward, VERIFY_PREFETCH);
    }

    private static native boolean runPrefetch(PrefetchHost host, int index, int count, boolean forward, boolean record);
    private static native long[] prefetchCounts();

    public static boolean turn(ReaderMode.Host target, int direction, Uri adoptVisible) {
        if (!enabled() || !(target instanceof IndexedHost) || direction == 0) return false;
        IndexedHost host = (IndexedHost) target;
        Session session = SESSIONS.get(host);
        if (host.readerSlideshow()) {
            close(host);
            return false;
        }
        if (session != null && !session.current(host)) {
            close(host);
            session = null;
        }
        if (session == null) {
            session = adopt(host, adoptVisible);
            if (session == null) return false;
            SESSIONS.put(host, session);
        }
        Request request = next(session.handle, direction, host.readerIndex());
        if (request == null) {
            close(host);
            return false;
        }
        if (request.generation == 0) {
            session.cancelDecode();
            return true;
        }
        if (!host.readerImage(request.index)) {
            close(host);
            return false;
        }
        Uri uri = session.sourceUri(host, request);
        if (uri == null) {
            close(host);
            return false;
        }

        session.cancelDecode();
        host.readerCancelLegacy();
        Decode job = new Decode(session, request, uri, host.readerIndex());
        session.decode = job;
        try {
            job.future = host instanceof LocalHost
                    ? ((LocalHost)host).decodeLocal(uri, job.handler)
                    : host.readerLoad(request.index, job.handler);
            if (job.future == null) job.fail();
            else job.handler.postDelayed(job, 40);
        } catch (RuntimeException failure) {
            job.fail();
        }
        return true;
    }

    private static Session adopt(IndexedHost host, Uri visible) {
        if (visible == null || !visible.equals(host.readerUri(-1))) return null;
        Object folder = host.readerFolderIdentity();
        RustPageList<?> pages = folder instanceof e ? ((e)folder).quickpicPageList()
                : folder instanceof CommonFolder ? ((CommonFolder)folder).quickpicPageList() : null;
        if (pages == null) return null;
        int index = host.readerIndex(), count = host.readerCount();
        long version = pages.generation();
        long handle = openLive(pages.nativeHandle(), version, count, index);
        if (handle == 0) return null;
        try {
            return new Session(host, folder, pages, version, count, visible, handle);
        } catch (OutOfMemoryError failure) {
            dispose(handle);
            return null;
        }
    }

    /** -1 leaves the original display path in charge. */
    public static int beforeDisplay(ReaderMode.Host host) {
        if (!OPT_IN) return -1;
        Session session = SESSIONS.get(host);
        if (session == null) return -1;
        if (session.applying) return 0;
        if (host instanceof IndexedHost && session.current((IndexedHost)host)) return 1;
        close(host);
        return -1;
    }

    public static void close(ReaderMode.Host host) {
        if (!OPT_IN) return;
        Session session = SESSIONS.remove(host);
        if (session != null) {
            try {
                session.cancelDecode();
            } finally {
                session.releaseHandle();
            }
        }
    }

    private static final class Request {
        final int index;
        final long generation;
        final String name;

        Request(int index, long generation, String name) {
            this.index = index;
            this.generation = generation;
            this.name = name;
        }
    }

    private static final class Session {
        final WeakReference<IndexedHost> host;
        final Object folder;
        final RustPageList<?> pages;
        final long pageGeneration;
        final int count;
        long handle;
        Uri displayed; // Android mirror: confirms the platform still shows the same book.
        Decode decode;
        boolean applying;

        Session(IndexedHost host, Object folder, RustPageList<?> pages, long version,
                int count, Uri displayed, long handle) {
            this.host = new WeakReference<>(host);
            this.folder = folder;
            this.pages = pages;
            this.pageGeneration = version;
            this.count = count;
            this.displayed = displayed;
            this.handle = handle;
        }

        boolean current(IndexedHost host) {
            return handle != 0 && folder == host.readerFolderIdentity() && count == host.readerCount()
                    && pages.generation() == pageGeneration && displayed.equals(host.readerUri(-1));
        }

        Uri sourceUri(IndexedHost host, Request request) {
            if (pages.generation() != pageGeneration) return null;
            Uri uri = host.readerUri(request.index);
            return uri != null && !Uri.EMPTY.equals(uri) ? uri : null;
        }

        boolean stillTargets(IndexedHost host, Request request, Uri target) {
            return pages.generation() == pageGeneration && target.equals(host.readerUri(request.index));
        }

        void cancelDecode() {
            Decode previous = decode;
            decode = null;
            if (previous != null) {
                if (previous.future != null) previous.future.cancel(false);
                previous.handler.removeCallbacks(previous);
                // Queued frame messages still own a reference and must be consumed.
            }
        }

        private synchronized void releaseHandle() {
            if (handle != 0) {
                dispose(handle);
                handle = 0;
            }
        }

        @Override protected void finalize() throws Throwable {
            try {
                releaseHandle();
            } finally {
                super.finalize();
            }
        }
    }

    private static final class Decode implements Handler.Callback, Runnable {
        final Session session;
        final Request request;
        final Uri target;
        final int baseIndex;
        final Handler handler = new Handler(Looper.getMainLooper(), this);
        Future<?> future;
        boolean completionSeen;

        Decode(Session session, Request request, Uri target, int baseIndex) {
            this.session = session;
            this.request = request;
            this.target = target;
            this.baseIndex = baseIndex;
        }

        boolean live(IndexedHost host) {
            return host != null && session.decode == this && session.current(host)
                    && host.readerIndex() == baseIndex && host.readerActive()
                    && ReaderMode.enabled(host.readerContext()) && !host.readerSlideshow()
                    && session.stillTargets(host, request, target);
        }

        @Override public boolean handleMessage(Message message) {
            if (message.what != 30 || !(message.obj instanceof ReaderMode.Frame)) return true;
            ReaderMode.Frame frame = (ReaderMode.Frame)message.obj;
            try {
                IndexedHost host = session.host.get();
                if (!live(host)) {
                    abandon();
                    return true;
                }
                if (!frame.readerReady() || !target.equals(frame.readerUri())) {
                    fail();
                    return true;
                }
                if (!finish(session.handle, request.generation, true)) return true;
                session.decode = null;
                handler.removeCallbacks(this);
                session.applying = true;
                try {
                    host.readerCommit(frame, request.index);
                    session.displayed = target;
                    ReaderMode.committedVisible(host,target);
                } catch (RuntimeException | Error failure) {
                    close(host);
                    throw failure;
                } finally {
                    session.applying = false;
                }
            } finally {
                frame.readerRelease();
            }
            return true;
        }

        private void abandon() {
            if (session.decode != this) return;
            finish(session.handle, request.generation, false);
            session.cancelDecode();
        }

        void fail() {
            IndexedHost host = session.host.get();
            boolean notify = live(host);
            abandon();
            if (notify) {
                Context context = host.readerContext();
                String language = context.getResources().getConfiguration().locale.getLanguage();
                Toast.makeText(context, "zh".equals(language) ? "圖片載入失敗" : "Could not load image",
                        Toast.LENGTH_SHORT).show();
            }
        }

        @Override public void run() {
            if (!live(session.host.get())) {
                abandon();
                return;
            }
            if (!future.isDone()) {
                handler.postDelayed(this, 40);
                return;
            }
            if (!completionSeen) {
                completionSeen = true;
                handler.post(this);
                return;
            }
            try {
                future.get();
            } catch (Exception ignored) {
                // The original reader reports a terminal failure in either case here.
            }
            fail();
        }
    }

    private static native long openLive(long list, long generation, int count, int visible);
    private static native Request next(long session, int direction, int visible);
    private static native boolean finish(long session, long generation, boolean ready);
    private static native void dispose(long session);
}
