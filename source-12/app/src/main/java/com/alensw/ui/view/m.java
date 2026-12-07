package com.alensw.ui.view;

import android.graphics.RectF;
import android.view.View;
import android.view.animation.Interpolator;

class m extends com.alensw.ui.view.bt {
    final RectF a;
    final int b;
    final int c;
    final int d;
    final int e;
    final float f;
    final float g;
    final com.alensw.ui.view.j h;
    private final int i;
    private final int j;
    private float k;
    private float l;

    m(com.alensw.ui.view.j jVar, View view, Interpolator interpolator, RectF rectF, int i, int i2, int i3, int i4, float f, float f2) {
        super(view, interpolator);
        this.h = jVar;
        this.a = rectF;
        this.b = i;
        this.c = i2;
        this.d = i3;
        this.e = i4;
        this.f = f;
        this.g = f2;
        this.i = this.h.ac * 4;
        this.j = this.h.ac * 4;
        this.k = -this.a.left;
        this.l = -this.a.top;
    }

    @Override
    public void a() {
        this.h.F = true;
        if (com.alensw.ui.view.j.b(this.h).a()) {
            com.alensw.ui.view.j.b(this.h).a((int) this.k, (int) this.l, this.b, this.c, 0, this.d, 0, this.e, this.i, this.j);
        } else {
            com.alensw.ui.view.j.b(this.h).a((int) this.k, (int) this.l, this.b, this.c, 0 - (this.i * 2), this.d + (this.i * 2), 0 - (this.j * 2), this.e + (this.j * 2), 0, 0);
        }
    }

    @Override
    public void a(float f) {
        float f2;
        float f3;
        if (!com.alensw.ui.view.j.b(this.h).b()) {
            c();
            b();
            return;
        }
        float fC = com.alensw.ui.view.j.b(this.h).c();
        float fD = com.alensw.ui.view.j.b(this.h).d();
        if (com.alensw.ui.view.j.b(this.h).a()) {
            f3 = this.d > 0 ? 0 - this.i : this.k;
            float f4 = this.d > 0 ? this.d + this.i : this.k;
            f2 = this.e > 0 ? 0 - this.j : this.l;
            float f5 = this.e > 0 ? this.e + this.j : this.l;
            if (fC >= f3) {
                f3 = fC > f4 ? f4 : fC;
            }
            if (fD >= f2) {
                f2 = fD > f5 ? f5 : fD;
            }
        } else {
            f2 = fD;
            f3 = fC;
        }
        this.h.b(this.k - f3, this.l - f2);
        this.k = f3;
        this.l = f2;
        if (com.alensw.ui.view.j.b(this.h).a()) {
            return;
        }
        if (this.i < this.a.left - 0.0f || this.i < this.f - this.a.right) {
            com.alensw.ui.view.j.b(this.h).g();
        }
        if (this.a.top > this.j + 0 || this.j < this.g - this.a.bottom) {
            com.alensw.ui.view.j.b(this.h).g();
        }
    }

    @Override
    public void b() {
        this.h.J = null;
        this.h.F = false;
        this.h.l();
    }

    @Override
    public void c() {
        super.c();
        this.h.J = null;
        this.h.F = false;
        com.alensw.ui.view.j.b(this.h).g();
    }
}
