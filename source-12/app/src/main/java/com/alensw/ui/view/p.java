package com.alensw.ui.view;

import android.graphics.Matrix;
import android.view.View;
import android.view.animation.Interpolator;

class p extends com.alensw.ui.view.bt {
    final boolean a;
    final boolean b;
    final boolean c;
    final Matrix d;
    final float e;
    final float f;
    final float g;
    final float h;
    final float i;
    final float j;
    final float k;
    final int l;
    final Runnable m;
    final float n;
    final com.alensw.ui.view.j o;
    private final Matrix p;
    private final Matrix q;
    private final Matrix r;

    p(com.alensw.ui.view.j jVar, View view, Interpolator interpolator, boolean z, boolean z2, boolean z3, Matrix matrix, float f, float f2, float f3, float f4, float f5, float f6, float f7, int i, Runnable runnable, float f8) {
        super(view, interpolator);
        this.o = jVar;
        this.a = z;
        this.b = z2;
        this.c = z3;
        this.d = matrix;
        this.e = f;
        this.f = f2;
        this.g = f3;
        this.h = f4;
        this.i = f5;
        this.j = f6;
        this.k = f7;
        this.l = i;
        this.m = runnable;
        this.n = f8;
        this.p = this.a ? new Matrix() : null;
        this.q = this.b ? new Matrix() : null;
        this.r = this.c ? new Matrix() : null;
    }

    @Override
    public void a() {
        this.o.I = this.a || this.b;
    }

    @Override
    public void a(float f) {
        this.o.S.set(this.d);
        if (this.a) {
            float f2 = (this.e + (this.f * f)) / this.e;
            this.p.setScale(f2, f2, this.g, this.h);
            this.o.S.postConcat(this.p);
        }
        if (this.b) {
            this.q.setRotate(this.i * f, this.g, this.h);
            this.o.S.postConcat(this.q);
            this.o.H = true;
        }
        if (this.c) {
            this.r.setTranslate(this.j * f, this.k * f);
            this.o.S.postConcat(this.r);
        }
        this.o.j();
        this.o.invalidate();
    }

    @Override
    public void b() {
        this.o.J = null;
        this.o.H = false;
        this.o.I = false;
        if (this.l != 0) {
            Matrix matrix = com.alensw.ui.view.j.a(this.o) != null ? this.o.U : this.o.R;
            Matrix matrix2 = com.alensw.ui.view.j.a(this.o) != null ? this.o.V : this.o.T;
            if (com.alensw.ui.view.j.c(this.o) != null) {
                com.alensw.ui.view.j.c(this.o).c(this.l);
            }
            if (com.alensw.ui.view.j.a(this.o) != null) {
                com.alensw.ui.view.j.a(this.o).c(this.l);
            }
            this.o.i();
            matrix.invert(this.o.S);
            this.o.S.postConcat(matrix2);
            this.o.j();
        }
        this.o.invalidate();
        if (this.m != null) {
            this.m.run();
        }
        if (this.o.I || this.o.K == null) {
            return;
        }
        this.o.K.onScaleChanged(this.n / this.e, false);
    }
}
