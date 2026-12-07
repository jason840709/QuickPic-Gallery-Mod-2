package com.alensw.ui.c;

class ce implements java.lang.Runnable {
    final com.alensw.ui.c.bz a;

    ce(com.alensw.ui.c.bz bzVar) {
        this.a = bzVar;
    }

    @Override
    public void run() {
        this.a.j.c(this.a.v);
        // Resume visible covers after restoring the old scroll position, independently of scanning.
        this.a.j.a(this.a.j.getFirstVisible(), this.a.j.getLastVisible(), false);
    }
}
