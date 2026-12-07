package com.alensw.ui.c;

class cw implements java.lang.Runnable {
    final android.view.animation.Animation a;
    final com.alensw.ui.c.cu b;

    cw(com.alensw.ui.c.cu cuVar, android.view.animation.Animation animation) {
        this.b = cuVar;
        this.a = animation;
    }

    @Override
    public void run() {
        if (!com.alensw.ui.c.cx.G) {
            this.b.D.setVisibility(8);
        }
        this.b.D.startAnimation(this.a);
    }
}
