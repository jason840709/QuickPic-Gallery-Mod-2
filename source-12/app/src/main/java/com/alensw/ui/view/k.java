package com.alensw.ui.view;

import android.view.View;
import android.view.animation.Interpolator;

class k extends com.alensw.ui.view.bt {
    final float a;
    final float b;
    final Runnable c;
    final com.alensw.ui.view.j d;
    private float e;
    private float f;

    k(com.alensw.ui.view.j jVar, View view, Interpolator interpolator, float f, float f2, Runnable runnable) {
        super(view, interpolator);
        this.d = jVar;
        this.a = f;
        this.b = f2;
        this.c = runnable;
        this.e = 0.0f;
        this.f = 0.0f;
    }

    @Override
    public void a() {
        this.d.F = true;
    }

    @Override
    public void a(float f) {
        float f2 = this.a * f;
        float f3 = this.b * f;
        this.d.b(f2 - this.e, f3 - this.f);
        this.e = f2;
        this.f = f3;
    }

    @Override
    public void b() {
        this.d.J = null;
        this.d.F = false;
        this.d.j();
        this.d.invalidate();
    }

    @Override
    public void c() {
        super.c();
        if (this.c != null) {
            this.c.run();
        }
    }
}
