package com.alensw.ui.c;

class f implements java.lang.Runnable {
    final java.lang.String a;
    final com.alensw.ui.c.a b;

    f(com.alensw.ui.c.a aVar, java.lang.String str) {
        this.b = aVar;
        this.a = str;
    }

    @Override
    public void run() {
        io.github.jason840709.quickpic.QuickApp.s.a(this.a);
    }
}
