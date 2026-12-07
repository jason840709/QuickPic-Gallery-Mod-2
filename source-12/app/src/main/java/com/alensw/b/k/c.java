package com.alensw.b.k;

/** A worker that cooperatively stops between jobs or wakes from either wait. */
public class c extends Thread {
    private volatile boolean a;

    public void a(Object queue) {
        a = true;
        try {
            if (queue != null) synchronized (queue) { queue.notifyAll(); }
            synchronized (this) { notifyAll(); }
            join();
        } catch (Throwable unavailable) {}
    }

    protected boolean a(int delayMillis) {
        if (delayMillis > 0) synchronized (this) {
            if (!a) try { wait(delayMillis); } catch (InterruptedException ignored) {}
        }
        return a;
    }

    @Override public synchronized void start() {
        a = false;
        try { super.start(); } catch (Throwable unavailable) {}
    }
}
