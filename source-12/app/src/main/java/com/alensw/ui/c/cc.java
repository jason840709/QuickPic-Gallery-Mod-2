package com.alensw.ui.c;

class cc implements java.lang.Runnable {
    final com.alensw.ui.c.cb a;

    cc(com.alensw.ui.c.cb cbVar) {
        this.a = cbVar;
    }

    @Override
    public void run() {
        if (this.a.a.j() > 0) {
            io.github.jason840709.quickpic.QuickApp.s.f(this.a.a.b(0));
        } else if (!this.a.a.p()) {
            android.widget.Toast.makeText(this.a.b.C, "Create blank picture failed!", 1).show();
            return;
        }
        int iD = this.a.b.l.d(this.a.a);
        if (this.a.b.H == 2) {
            this.a.b.j.requestLayout();
            this.a.b.j.b(iD);
        }
    }
}
