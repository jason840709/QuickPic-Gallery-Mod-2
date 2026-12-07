package com.alensw.ui.c;

class b implements java.lang.Runnable {
    final com.alensw.ui.c.m a;
    final android.content.Intent b;
    final com.alensw.ui.c.a c;

    b(com.alensw.ui.c.a aVar, com.alensw.ui.c.m mVar, android.content.Intent intent) {
        this.c = aVar;
        this.a = mVar;
        this.b = intent;
    }

    @Override
    public void run() {
        this.a.a(this.b);
    }
}
