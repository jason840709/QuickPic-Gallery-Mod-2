package com.alensw.ui.c;

class cg implements java.lang.Runnable {
    final com.alensw.ui.c.bz a;

    cg(com.alensw.ui.c.bz bzVar) {
        this.a = bzVar;
    }

    @Override
    public void run() {
        if (this.a.C.q()) {
            this.a.C.d(false);
        }
        this.a.j.requestLayout();
        com.alensw.ui.a.f.a((android.content.Context) this.a.C, 17039380, (java.lang.CharSequence) this.a.g(io.quickpic.eink.R.string.excluded_tips));
    }
}
