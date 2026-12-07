package com.alensw.ui.view;

import android.view.View;
import android.view.animation.Interpolator;

class d extends com.alensw.ui.view.bt {
    final com.alensw.ui.view.a a;

    d(com.alensw.ui.view.a aVar, View view, Interpolator interpolator) {
        super(view, interpolator);
        this.a = aVar;
    }

    @Override
    public void a(float f) {
        int i = (int) (this.a.c * f);
        if (!com.alensw.ui.view.a.a(this.a)) {
            i = this.a.c - i;
        }
        this.a.b(i);
    }

    @Override
    public void b() {
        com.alensw.ui.view.a.b(this.a).run();
    }
}
