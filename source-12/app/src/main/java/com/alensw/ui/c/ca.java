package com.alensw.ui.c;

class ca implements java.lang.Runnable {
    final int a;
    final com.alensw.ui.c.bz b;

    ca(com.alensw.ui.c.bz bzVar, int i) {
        this.b = bzVar;
        this.a = i;
    }

    @Override
    public void run() {
        this.b.v = this.a;
        this.b.j.b(this.b.v, true);
    }
}
