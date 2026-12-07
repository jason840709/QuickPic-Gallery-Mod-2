package com.alensw.ui.view;

class l implements Runnable {
    final int a;
    final com.alensw.ui.view.j b;

    l(com.alensw.ui.view.j jVar, int i) {
        this.b = jVar;
        this.a = i;
    }

    @Override
    public void run() {
        if (com.alensw.ui.view.j.a(this.b) != null) {
            com.alensw.ui.view.j.a(this.b).m();
            com.alensw.ui.view.j.a(this.b, (com.alensw.b.h.j) null);
        }
        this.b.G = false;
        this.b.A = 0;
        this.b.invalidate();
        if (this.b.K != null) {
            this.b.K.turnPage(this.a);
        }
    }
}
