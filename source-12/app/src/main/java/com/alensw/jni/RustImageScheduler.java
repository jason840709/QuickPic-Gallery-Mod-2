// SPDX-License-Identifier: MIT
package com.alensw.jni;

import android.os.Process;
import android.util.Log;
import java.util.Arrays;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/** Starts platform threads and invokes the original Android decoding tasks. */
public final class RustImageScheduler {
    private static final AtomicInteger THREADS = new AtomicInteger();
    private static final String TAG = "QuickPicImageScheduler";
    private final long handle;
    private final int priority;

    private RustImageScheduler(long handle, int priority) {
        this.handle = handle;
        this.priority = priority;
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

    public static RustImageScheduler create(int core, int max, int queue, int priority) {
        if (!Library.AVAILABLE) return null;
        long handle = open(core, max, queue);
        if (handle == 0) return null;
        try {
            return new RustImageScheduler(handle, priority);
        } catch (OutOfMemoryError error) {
            close(handle);
            throw error;
        }
    }

    public void submit(Runnable job) {
        if (job == null) throw new NullPointerException("Image loader job");
        Runnable[] discarded = new Runnable[1];
        while (true) {
            int result = offer(handle, job, discarded);
            if (result == 0) return;
            if (result == 1) {
                spawn(job);
                return;
            }
            if (result != 2) throw new IllegalStateException("Image job was not scheduled");
            Runnable previous = discarded[0];
            discarded[0] = null;
            cancel(previous);
        }
    }

    public void submitFuture(Runnable job) {
        try {
            submit(job);
        } catch (Throwable failure) {
            Log.e(TAG, "execute", failure);
        }
    }

    public void submitRunnable(Runnable task) {
        submit(new java.util.concurrent.FutureTask<Void>(task, null));
    }

    interface Discardable extends Runnable {
        void discarded();
    }

    private static void cancel(Runnable task) {
        if (task instanceof Discardable) ((Discardable)task).discarded();
        else if (task instanceof Future<?>) ((Future<?>)task).cancel(false);
    }

    void submitBatch(Runnable[] jobs, int size, Runnable[] starts, Runnable[] discarded,
                     long view, int[] slots) {
        try {
            int count = offerViewportBatch(handle, jobs, size, starts, discarded, view, slots);
            if (count < 0) {
                // A failed batch has not changed the pool.
                for (int index = 0; index < size; index++) cancel(jobs[index]);
                throw new IllegalStateException("Thumbnail batch was not admitted");
            }
            for (int index = 0; index < size && discarded[index] != null; index++) {
                cancel(discarded[index]);
            }
            for (int index = 0; index < count; index++) {
                try {
                    spawn(starts[index]);
                } catch (Throwable failure) {
                    cancel(starts[index]);
                    for (int skipped = index + 1; skipped < count; skipped++) {
                        abandon(handle);
                        cancel(starts[skipped]);
                    }
                    throw failure;
                }
            }
        } finally {
            // The next viewport may be shorter. Drop all used references before reusing these buffers.
            Arrays.fill(jobs, 0, size, null);
            Arrays.fill(starts, 0, size, null);
            Arrays.fill(discarded, 0, size, null);
        }
    }

    void viewport(long owner, int first, int end, int direction) {
        Runnable[] retired = enterViewport(handle, owner, first, end, direction);
        if (retired != null) for (Runnable task : retired) cancel(task);
    }

    void clearPending() {
        Runnable[] waiting = drain(handle);
        if (waiting == null) throw new IllegalStateException("Could not clear the image queue");
        for (Runnable job : waiting) cancel(job);
    }

    void prestart() {
        if (reserveIdle(handle)) spawn(null);
    }

    private void spawn(Runnable first) {
        try {
            Thread worker = new Thread(() -> run(first), "QuickPicImage-" + THREADS.incrementAndGet());
            worker.start();
        } catch (Throwable failure) {
            abandon(handle);
            throw failure;
        }
    }

    private void run(Runnable task) {
        boolean ended = false;
        try {
            Process.setThreadPriority(priority);
            if (task == null) task = take(handle);
            while (task != null) {
                task.run();
                task = take(handle);
            }
            ended = true;
        } finally {
            if (!ended) {
                Runnable next = replacement(handle);
                if (next != null) spawn(next);
            }
        }
    }

    @Override protected void finalize() throws Throwable {
        try {
            close(handle);
        } finally {
            super.finalize();
        }
    }

    private static native long open(int core, int max, int queue);
    private static native int offer(long handle, Runnable task, Runnable[] removed);
    private static native int offerViewportBatch(long handle, Runnable[] jobs, int count, Runnable[] starts,
                                                Runnable[] discarded, long owner, int[] slots);
    private static native Runnable[] enterViewport(long handle, long owner, int first, int end, int direction);
    private static native Runnable[] drain(long handle);
    private static native boolean reserveIdle(long handle);
    private static native Runnable take(long handle);
    private static native void abandon(long handle);
    private static native Runnable replacement(long handle);
    private static native void close(long handle);
}
