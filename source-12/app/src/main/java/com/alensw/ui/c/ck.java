package com.alensw.ui.c;

class ck implements java.lang.Runnable {
    final com.alensw.ui.c.cj a;

    ck(com.alensw.ui.c.cj cjVar) {
        this.a = cjVar;
    }

    @Override
    public void run() {
        if (!io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumHidden()) {
            this.a.b.l.f(this.a.a);
            this.a.b.l.a(true);
            if (this.a.b.C.q()) {
                this.a.b.C.d(false);
            }
        }
        this.a.b.j.requestLayout();
    }
}
