package com.alensw.ui.c;

class h implements java.lang.Runnable {
    final com.alensw.a.e a;
    final com.alensw.a.e b;
    final java.lang.Runnable c;
    final com.alensw.ui.c.a d;

    h(com.alensw.ui.c.a aVar, com.alensw.a.e eVar, com.alensw.a.e eVar2, java.lang.Runnable runnable) {
        this.d = aVar;
        this.a = eVar;
        this.b = eVar2;
        this.c = runnable;
    }

    @Override
    public void run() {
        this.a.b(false);
        this.d.b.post(new com.alensw.ui.c.i(this));
    }
}
