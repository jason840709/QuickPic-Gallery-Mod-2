package com.alensw.ui.view;

import android.graphics.Color;
import android.view.View;
import android.view.animation.Interpolator;

public abstract class r extends com.alensw.ui.view.bt {
    private final int a;
    private final int b;
    private final int c;
    private final int d;
    private final int e;
    private final int f;
    private final int g;
    private final int h;

    public r(View view, Interpolator interpolator, int i, int i2) {
        super(view, interpolator);
        this.a = Color.alpha(i);
        this.b = Color.red(i);
        this.c = Color.green(i);
        this.d = Color.blue(i);
        this.e = Color.alpha(i2) - this.a;
        this.f = Color.red(i2) - this.b;
        this.g = Color.green(i2) - this.c;
        this.h = Color.blue(i2) - this.d;
    }

    @Override
    public void a(float f) {
        a(Color.argb(this.a + ((int) (this.e * f)), this.b + ((int) (this.f * f)), this.c + ((int) (this.g * f)), this.d + ((int) (this.h * f))));
    }

    public abstract void a(int i);
}
