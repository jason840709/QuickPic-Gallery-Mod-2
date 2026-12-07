package com.alensw.ui.activity;

import android.graphics.Canvas;
import android.graphics.Picture;

final class n extends com.b.a.l {
    n(Picture picture, int i, int i2) {
        super(picture, i, i2);
    }

    @Override
    public void draw(Canvas canvas) {
        canvas.save();
        canvas.scale(-1.0f, 1.0f, getBounds().exactCenterX(), 0.0f);
        super.draw(canvas);
        canvas.restore();
    }
}
