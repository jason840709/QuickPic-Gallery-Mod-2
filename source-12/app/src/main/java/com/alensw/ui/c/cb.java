package com.alensw.ui.c;

class cb implements java.lang.Runnable {
    final com.alensw.a.e a;
    final com.alensw.ui.c.bz b;

    cb(com.alensw.ui.c.bz bzVar, com.alensw.a.e eVar) {
        this.b = bzVar;
        this.a = eVar;
    }

    @Override
    public void run() {
        int iA = this.b.l.a(this.a);
        if (iA >= 0) {
            this.b.j.b(iA);
        } else {
            this.b.a(this.a, new com.alensw.ui.c.cc(this));
        }
    }
}
