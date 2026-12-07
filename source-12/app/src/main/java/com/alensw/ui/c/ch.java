package com.alensw.ui.c;

class ch implements com.alensw.ui.a.s {
    final com.alensw.a.o a;
    final java.lang.Runnable b;
    final com.alensw.ui.c.bz c;

    ch(com.alensw.ui.c.bz bzVar, com.alensw.a.o oVar, java.lang.Runnable runnable) {
        this.c = bzVar;
        this.a = oVar;
        this.b = runnable;
    }

    @Override
    public void onTextConfirmed(java.lang.String str) {
        com.alensw.a.e eVar = new com.alensw.a.e(str, -1);
        this.a.a(eVar);
        this.c.l.f(eVar);
        this.c.l.e(eVar);
        this.b.run();
    }
}
