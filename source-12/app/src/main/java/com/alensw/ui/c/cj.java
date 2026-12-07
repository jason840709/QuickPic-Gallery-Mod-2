package com.alensw.ui.c;

class cj implements java.lang.Runnable {
    final com.alensw.a.e a;
    final com.alensw.ui.c.bz b;

    cj(com.alensw.ui.c.bz bzVar, com.alensw.a.e eVar) {
        this.b = bzVar;
        this.a = eVar;
    }

    @Override
    public void run() {
        this.b.a(this.a, true, (java.lang.Runnable) new com.alensw.ui.c.ck(this));
    }
}
