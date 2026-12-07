package com.alensw.b.k;

import java.util.concurrent.ThreadFactory;

class i implements ThreadFactory {
    private final int a;
    public i(int priority) { a = priority; }
    static int a(i factory) { return factory.a; }
    @Override public Thread newThread(Runnable work) { return new j(this, work); }
}
