package com.alensw.jni;

import java.lang.ref.WeakReference;
import java.util.concurrent.ConcurrentHashMap;

/** Batches original decode jobs. Geometry, Bitmap configuration and sampling stay in the Android worker. */
public final class RustThumbnailQueue {
    private static final int BATCH_LIMIT = 128;
    private static final ThreadLocal<Viewport> VIEWPORT = new ThreadLocal<>();
    // QuickApp constructs exactly one thumbnail service per process.
    private static volatile RustThumbnailQueue grid;
    private final RustImageScheduler scheduler;

    private RustThumbnailQueue(RustImageScheduler scheduler) { this.scheduler = scheduler; }

    public static RustThumbnailQueue create(int core) {
        RustImageScheduler scheduler = RustImageScheduler.create(core, core + 2, 256, 5);
        if (scheduler == null) return null;
        scheduler.prestart();
        return grid = new RustThumbnailQueue(scheduler);
    }

    private static final class Task implements RustImageScheduler.Discardable {
        final ConcurrentHashMap<Object,Object> active;
        final Object key;
        final Runnable delegate;
        Task(ConcurrentHashMap<Object,Object> active, Object key, Runnable delegate) {
            this.active = active;
            this.key = key;
            this.delegate = delegate;
        }
        @Override public void run() {
            try { delegate.run(); } finally { discarded(); }
        }
        @Override public void discarded() { active.remove(key, delegate); }
    }

    private static final class Viewport {
        final Runnable[] jobs = new Runnable[BATCH_LIMIT];
        final Runnable[] starts = new Runnable[BATCH_LIMIT];
        final Runnable[] discarded = new Runnable[BATCH_LIMIT];
        final int[] positions = new int[BATCH_LIMIT];
        WeakReference<Object> surface = new WeakReference<>(null);
        long id;
        int direction, position, size;
        boolean active;
        RustThumbnailQueue owner;

        void flush() {
            int count = size;
            if (count == 0) return;
            size = 0;
            owner.scheduler.submitBatch(jobs, count, starts, discarded, id, positions);
        }
    }

    public static boolean beginViewport(Object adapter, int first, int end, int direction) {
        RustThumbnailQueue current = grid;
        if (current == null || first < 0 || end <= first) return false;
        Viewport view = VIEWPORT.get();
        if (view == null) {
            view = new Viewport();
            VIEWPORT.set(view);
        } else if (view.active) {
            return false;
        }
        if (view.surface.get() != adapter) {
            view.surface = new WeakReference<>(adapter);
            view.id++;
            view.direction = 0;
        }
        if (direction != 0) view.direction = direction;
        current.scheduler.viewport(view.id, first, end, view.direction);
        view.position = -1;
        view.owner = current;
        view.active = true;
        return true;
    }
    public static void position(int index) {
        Viewport view = VIEWPORT.get();
        if (view != null && view.active) view.position = index;
    }
    public static void finishViewport() {
        Viewport view = VIEWPORT.get();
        if (view == null || !view.active) return;
        try { view.flush(); }
        finally {
            view.owner = null;
            view.active = false;
        }
    }

    public void submit(ConcurrentHashMap<Object,Object> active, Object key, Runnable task) {
        // Match original execute(): admit each request immediately, in FIFO order.
        scheduler.submit(new Task(active, key, task));
    }

    public void clearPending() {
        Viewport view = VIEWPORT.get();
        if (view != null && view.active && view.owner == this) {
            // A caller may clear during a viewport callback. Do not let
            // finishViewport re-submit jobs buffered before that clear.
            for (int i = 0; i < view.size; i++) {
                ((Task)view.jobs[i]).discarded();
                view.jobs[i] = null;
            }
            view.size = 0;
        }
        scheduler.clearPending();
    }
}
