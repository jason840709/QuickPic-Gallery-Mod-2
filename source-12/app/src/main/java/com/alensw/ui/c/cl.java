package com.alensw.ui.c;

class cl implements java.lang.Runnable {
    final com.alensw.ui.c.bz a;

    cl(com.alensw.ui.c.bz bzVar) {
        this.a = bzVar;
    }

    @Override
    public void run() {
        this.a.y();
    }
}
