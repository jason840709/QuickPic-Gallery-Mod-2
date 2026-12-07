package com.alensw.ui.c;

class cd implements com.alensw.a.aj {
    final com.alensw.a.e a;
    final com.alensw.ui.c.bz b;

    cd(com.alensw.ui.c.bz bzVar, com.alensw.a.e eVar) {
        this.b = bzVar;
        this.a = eVar;
    }

    @Override
    public void onThumbnailDecoded(java.lang.Object obj, com.alensw.b.h.h hVar) {
        if (this.b.H == 2) {
            io.github.jason840709.quickpic.QuickApp.v.a(this.a, (com.alensw.b.a.c) hVar.l());
            this.b.j.h();
        }
    }
}
