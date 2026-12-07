package com.alensw.a;

class t implements java.util.concurrent.Callable {
    final boolean a;
    final String b;
    final com.alensw.a.s c;

    t(com.alensw.a.s sVar, boolean z, String str) {
        this.c = sVar;
        this.a = z;
        this.b = str;
    }

    public java.util.HashMap a() {
        return io.github.jason840709.quickpic.QuickApp.s.a(this.b, this.a ? com.alensw.a.ba.m : com.alensw.a.ba.l);
    }

    @Override
    public Object call() {
        return a();
    }
}
