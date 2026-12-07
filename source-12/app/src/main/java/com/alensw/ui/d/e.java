package com.alensw.ui.d;

import android.graphics.Canvas;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;

/** On all supported Android releases, the canvas can clip the wrapped background directly. */
final class e extends InsetDrawable {
    private final Path circle = new Path();
    private int size;

    e(Drawable content, int inset) { super(content, inset); }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        int diameter = Math.min(bounds.width(), bounds.height());
        if (diameter != size) {
            size = diameter;
            circle.reset();
            circle.addCircle(bounds.exactCenterX(), bounds.exactCenterY(), 39f * size / 96f, Path.Direction.CW);
        }
        canvas.save();
        canvas.clipPath(circle);
        super.draw(canvas);
        canvas.restore();
    }
}
