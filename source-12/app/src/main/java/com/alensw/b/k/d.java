package com.alensw.b.k;

import java.util.concurrent.FutureTask;

public class d extends FutureTask<Object> {
    private final k a;
    public d(k job) { super(job); a = job; }
    public k b() { return a; }
    @Override public boolean cancel(boolean interrupt) {
        boolean cancelled = super.cancel(interrupt);
        if (cancelled) a.onTaskCancelled();
        return cancelled;
    }
    @Override public void done() { a.onTaskDone(); }
    @Override public boolean equals(Object other) {
        return other instanceof d && a.equals(((d)other).a);
    }
    @Override public int hashCode() { return a.hashCode(); }
}
