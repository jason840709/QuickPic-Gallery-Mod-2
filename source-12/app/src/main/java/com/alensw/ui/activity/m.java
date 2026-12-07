package com.alensw.ui.activity;

import android.graphics.Canvas;
import android.graphics.Picture;
import android.graphics.Rect;

final class m extends com.b.a.l {
    m(Picture picture, int i, int i2) {
        super(picture, i, i2);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        canvas.save();
        canvas.rotate(270.0f, bounds.exactCenterX(), bounds.centerY());
        super.draw(canvas);
        canvas.restore();
    }
}
