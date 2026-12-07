package com.alensw.b.h;

import android.graphics.Rect;
import android.os.Build;
import android.view.View;

/** Coalesces requested regions and cancels the current decode on detach. */
class p implements com.alensw.b.k.k {
    private final n picture;
    private volatile boolean cancelled;
    private int active=-1;
    private a decoding;
    private final com.alensw.b.i.b pending=new com.alensw.b.i.b(1024);

    p(n picture) { this.picture=picture; }

    private int take() {
        synchronized (pending) {
            if (pending.c()==0 && !cancelled) {
                try { pending.wait(100L); } catch (InterruptedException ignored) {}
            }
            active=pending.c()>0 ? pending.b() : -1;
            return active;
        }
    }
    @Override public void onTaskCancelled() { cancelled=true; c(); }
    public boolean a(int key) {
        synchronized (pending) {
            if (pending.a(key) || active==key) return false;
            pending.b(key);
            pending.notifyAll();
            return true;
        }
    }
    @Override public void onTaskDone() {}
    public void c() {
        synchronized (pending) {
            pending.a();
            pending.notifyAll();
        }
        synchronized (this) {
            if (decoding!=null) decoding.requestCancelDecode();
        }
    }
    @Override public Object call() { return d(); }
    public Void d() {
        Rect tile=new Rect();
        while (!cancelled) {
            int key=take();
            if (key==-1) continue;
            a options=a.e();
            synchronized (this) { decoding=options; }
            int level=m.a(key), edge=m.b<<level;
            int x=m.c(key), y=m.d(key);
            tile.set(x,y,x+edge,y+edge);
            Rect visible=picture.visible;
            boolean needed;
            synchronized (visible) { needed=level==picture.level && Rect.intersects(tile,visible); }
            if (needed) picture.decodeTile(key,tile,options);
            View refresh;
            synchronized (pending) {
                active=-1;
                refresh=pending.c()==0 ? picture.view : null;
            }
            if (refresh!=null) {
                if (Build.VERSION.SDK_INT>=16) refresh.postInvalidateOnAnimation();
                else refresh.postInvalidate();
            }
            synchronized (this) { decoding=null; }
            a.a(options);
        }
        return null;
    }
}
