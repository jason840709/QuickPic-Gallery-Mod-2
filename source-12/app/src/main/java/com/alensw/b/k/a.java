package com.alensw.b.k;

import android.os.Build;
import android.util.Log;
import java.util.concurrent.*;

/** Shared worker pool. Saturation displaces the oldest queued request. */
public class a extends ThreadPoolExecutor {
    public static final boolean b = Build.VERSION.SDK_INT >= 11;
    public static final int c = Math.max(Runtime.getRuntime().availableProcessors(), b ? 2 : 1);

    public a(int core, int maximum, int capacity, int priority) {
        super(core, maximum, 10, TimeUnit.SECONDS, new LinkedBlockingQueue<Runnable>(capacity), new i(priority));
        super.setRejectedExecutionHandler(new b(this));
    }

    public static a a(int threads, int priority) {
        return new a(threads, threads, Integer.MAX_VALUE, priority);
    }

    public d a(k job) { return a(new d(job)); }

    public d a(d future) {
        try {
            super.execute(future);
        } catch (Throwable failure) {
            Log.e("AsyncExecutor", "execute", failure);
        }
        return future;
    }

    public void a() {
        try {
            BlockingQueue<Runnable> queue = getQueue();
            Runnable next;
            while ((next = queue.poll()) != null) a(next);
        } catch (Throwable failure) {
            Log.e("AsyncExecutor", "clear", failure);
        }
    }

    protected void a(Runnable dropped) {
        if (dropped instanceof Future<?>) ((Future<?>) dropped).cancel(false);
    }
}
