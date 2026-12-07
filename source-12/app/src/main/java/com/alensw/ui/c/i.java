package com.alensw.ui.c;

class i implements java.lang.Runnable {
    final com.alensw.ui.c.h a;

    i(com.alensw.ui.c.h hVar) {
        this.a = hVar;
    }

    @Override
    public void run() {
        this.a.b.a(this.a.a, true);
        this.a.d.c(false);
        if (this.a.c != null) {
            this.a.c.run();
        }
    }
}
