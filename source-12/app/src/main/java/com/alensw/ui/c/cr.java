package com.alensw.ui.c;

class cr implements java.lang.Runnable {
    final boolean a;
    final com.alensw.ui.c.bz b;

    cr(com.alensw.ui.c.bz bzVar, boolean z) {
        this.b = bzVar;
        this.a = z;
    }

    @Override
    public void run() {
        io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumHidden(this.a);
        this.b.a(false);
    }
}
