package com.alensw.ui.c;

class cz implements java.lang.Runnable {
    final com.alensw.ui.c.cu a;
    final com.alensw.ui.c.cu b;
    final com.alensw.ui.c.cx c;

    cz(com.alensw.ui.c.cx cxVar, com.alensw.ui.c.cu cuVar, com.alensw.ui.c.cu cuVar2) {
        this.c = cxVar;
        this.a = cuVar;
        this.b = cuVar2;
    }

    @Override
    public void run() {
        this.a.I = false;
        this.a.e(0);
        com.alensw.ui.c.cx.a(this.c).removeView(this.a.D);
        if (this.b != null) {
            this.b.clearTransitionHighlight();
        }
    }
}
