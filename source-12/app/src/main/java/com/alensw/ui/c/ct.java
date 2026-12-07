package com.alensw.ui.c;

class ct implements com.alensw.a.aj, java.lang.Runnable {
    final com.alensw.ui.c.bz a;
    private final java.util.concurrent.atomic.AtomicReference b = new java.util.concurrent.atomic.AtomicReference();
    private final com.alensw.a.p c;
    private final com.alensw.a.e d;
    private final int e;
    private int f;

    public ct(com.alensw.ui.c.bz bzVar, com.alensw.a.e eVar, com.alensw.a.p pVar, int i, int i2) {
        this.a = bzVar;
        this.c = pVar;
        this.d = eVar;
        this.e = i;
        this.f = i2;
    }

    @Override
    public void onThumbnailDecoded(java.lang.Object obj, com.alensw.b.h.h hVar) {
        this.b.set(hVar.l());
        this.a.j.a(this);
    }

    @Override
    public void run() {
        com.alensw.b.h.h hVar = (com.alensw.b.h.h) this.b.getAndSet(null);
        if (this.a.H == 2 && this.c.c()) {
            this.c.a(this.f, hVar);
            this.a.j.d(this.a.l.b(this.d));
            if (this.f + 1 < java.lang.Math.min(this.e, this.d.j())) {
                com.alensw.a.ah ahVar = io.github.jason840709.quickpic.QuickApp.t;
                com.alensw.a.e eVar = this.d;
                int i = this.f + 1;
                this.f = i;
                ahVar.a(eVar.e(i), false, (com.alensw.a.aj) this);
            }
        }
        if (hVar != null) {
            hVar.m();
        }
    }
}
