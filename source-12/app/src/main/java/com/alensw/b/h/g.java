package com.alensw.b.h;

import android.os.SystemClock;
import com.alensw.jni.AnimationPlayback;

/** Drives native frame timing while recycling the two existing buffers. */
class g implements com.alensw.b.k.k {
    // Name used by the retained AnimationPlayback timing adapter.
    private final d a;
    private volatile boolean cancelled;
    private final com.alensw.b.k.f queue=new com.alensw.b.k.f();
    private final Object frameDelay=new Object();

    g(d movie) { this.a=movie; }

    private f take() {
        synchronized (queue) {
            f frame=(f)queue.b();
            if (frame==null && !cancelled) {
                try { queue.wait(100L); } catch (InterruptedException ignored) {}
            }
            return frame;
        }
    }
    @Override public void onTaskCancelled() {
        cancelled=true;
        synchronized (frameDelay) { frameDelay.notifyAll(); }
        c();
    }
    public void a(f frame) {
        synchronized (queue) {
            queue.a(frame);
            queue.notifyAll();
        }
    }
    @Override public void onTaskDone() {}
    public void c() {
        synchronized (queue) {
            queue.a();
            queue.notifyAll();
        }
    }
    @Override public Object call() { return d(); }
    public Void d() {
        while (!cancelled) {
            f frame=take();
            if (frame==null) continue;
            if (!AnimationPlayback.beforeFrame(this)) return null;
            long started=SystemClock.uptimeMillis();
            frame.c=a.k;
            int delay=a.decodeFrame(frame.c,frame.a,frame.b);
            a.advance();
            if (delay>0 && !cancelled) a.handler.post(frame);
            long elapsed=SystemClock.uptimeMillis()-started;
            delay=AnimationPlayback.delayAfterFrame(this,delay,Math.max(delay-(int)elapsed,10));
            if (delay<0) return null;
            if (!cancelled) {
                synchronized (frameDelay) {
                    try { frameDelay.wait(delay); } catch (InterruptedException ignored) {}
                }
            }
        }
        return null;
    }
}
