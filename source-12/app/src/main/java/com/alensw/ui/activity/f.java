package com.alensw.ui.activity;

import android.graphics.Canvas;
import android.graphics.Picture;
import android.graphics.Rect;

class f extends com.b.a.l {
    final boolean a;
    final e b;

    f(e eVar, Picture picture, int i, int i2, boolean z) {
        super(picture, i, i2);
        this.b = eVar;
        this.a = z;
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        canvas.save();
        canvas.rotate(this.a ? 270.0f : 90.0f, bounds.exactCenterX(), bounds.centerY());
        super.draw(canvas);
        canvas.restore();
    }
}
