package com.alensw.b.k;

import android.util.Log;
import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;

class b implements RejectedExecutionHandler {
    final a a;
    b(a executor) { a = executor; }
    @Override public void rejectedExecution(Runnable incoming, ThreadPoolExecutor pool) {
        if (pool.isShutdown()) return;
        try {
            Runnable oldest = pool.getQueue().poll();
            a.a(oldest);
            pool.execute(incoming);
            Log.w("AsyncExecutor", "discard: " + oldest + " -> " + incoming);
        } catch (Throwable failure) {
            Log.e("AsyncExecutor", "discard " + incoming, failure);
        }
    }
}
