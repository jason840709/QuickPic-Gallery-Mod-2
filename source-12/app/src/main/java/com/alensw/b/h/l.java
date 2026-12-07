package com.alensw.b.h;
import android.util.Log;
import java.util.concurrent.atomic.AtomicInteger;

/** A cache value and a drawable may share one resource until its last release. */
public abstract class l extends com.alensw.b.a.c {
    private final AtomicInteger references=new AtomicInteger(1);
    protected void a() {}
    public Object l() {
        references.incrementAndGet();
        return this;
    }
    public int m() {
        int count=references.decrementAndGet();
        if (count==0) a();
        else if (count<0) Log.e("RefObject","error release: "+count+", "+this);
        return count;
    }
    protected int n() { return references.get(); }
}
