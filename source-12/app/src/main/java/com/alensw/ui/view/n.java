package com.alensw.ui.view;

import android.view.View;
import android.view.animation.Interpolator;

class n extends com.alensw.ui.view.bt {
    final float a;
    final float b;
    final float c;
    final float d;
    final float e;
    final com.alensw.ui.view.j f;

    n(com.alensw.ui.view.j jVar, View view, Interpolator interpolator, float f, float f2, float f3, float f4, float f5) {
        super(view, interpolator);
        this.f = jVar;
        this.a = f;
        this.b = f2;
        this.c = f3;
        this.d = f4;
        this.e = f5;
    }

    @Override
    public void a() {
        this.f.I = true;
    }

    @Override
    public void a(float f) {
        this.f.b(this.a + (this.b * f), this.c, this.d);
        this.f.c(0.0f);
    }

    @Override
    public void b() {
        this.f.J = null;
        this.f.I = false;
        this.f.b(this.e, this.c, this.d);
        this.f.c(0.0f);
    }
}
