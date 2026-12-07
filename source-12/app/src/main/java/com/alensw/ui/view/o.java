package com.alensw.ui.view;

import android.graphics.Camera;
import android.graphics.Matrix;
import android.view.View;
import android.view.animation.Interpolator;

class o extends com.alensw.ui.view.bt {
    final Camera a;
    final boolean b;
    final Matrix c;
    final float d;
    final float e;
    final Matrix f;
    final Runnable g;
    final com.alensw.ui.view.j h;

    o(com.alensw.ui.view.j jVar, View view, Interpolator interpolator, Camera camera, boolean z, Matrix matrix, float f, float f2, Matrix matrix2, Runnable runnable) {
        super(view, interpolator);
        this.h = jVar;
        this.a = camera;
        this.b = z;
        this.c = matrix;
        this.d = f;
        this.e = f2;
        this.f = matrix2;
        this.g = runnable;
    }

    @Override
    public void a() {
        this.h.I = true;
    }

    @Override
    public void a(float f) {
        float f2 = 180.0f * f;
        this.a.save();
        if (this.b) {
            this.a.rotateY(f2);
        } else {
            this.a.rotateX(f2);
        }
        this.a.getMatrix(this.c);
        this.a.restore();
        this.c.preScale(0.2f, 0.2f);
        this.c.postScale(5.0f, 5.0f);
        this.c.preTranslate(-this.d, -this.e);
        this.c.postTranslate(this.d, this.e);
        this.h.S.set(this.f);
        this.h.S.postConcat(this.c);
        this.h.j();
        this.h.invalidate();
    }

    @Override
    public void b() {
        this.h.I = false;
        this.h.invalidate();
        if (this.g != null) {
            this.g.run();
        }
    }
}
