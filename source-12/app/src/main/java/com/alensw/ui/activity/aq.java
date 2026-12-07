package com.alensw.ui.activity;

import android.view.View;
import android.view.animation.Interpolator;

class aq extends com.alensw.ui.view.r {
    final int a;
    final ao b;

    aq(ao aoVar, View view, Interpolator interpolator, int i, int i2, int i3) {
        super(view, interpolator, i, i2);
        this.b = aoVar;
        this.a = i3;
    }

    @Override
    public void a(int i) {
        this.b.g(i);
    }

    @Override
    public void b() {
        this.b.g(this.a);
    }
}
