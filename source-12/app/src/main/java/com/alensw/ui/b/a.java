package com.alensw.ui.b;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.view.animation.AnimationUtils;

/** Folder icon whose hinged top animates separately from its base. */
public class a extends InsetDrawable {
    private static final int IDLE = 0, OPENING = 1, OPEN = 2, CLOSING = 3;
    private static final long DURATION = 300;
    private static final float HINGE_HEIGHT = 0.3125f, HINGE_X = 0.28125f;
    private int state;
    private long start;
    private Bitmap flap;
    private final Paint bitmapPaint = new Paint(6);

    public a(Drawable icon, boolean initiallyOpen) {
        super(icon, 0);
        state = initiallyOpen ? OPEN : IDLE;
    }

    public void a() {
        state = OPENING;
        start = AnimationUtils.currentAnimationTimeMillis();
        invalidateSelf();
    }

    @Override public void draw(Canvas canvas) {
        float elapsed = Math.min(DURATION, AnimationUtils.currentAnimationTimeMillis() - start);
        if (elapsed >= DURATION) {
            if (state == OPENING) state = OPEN;
            else if (state == CLOSING) {
                state = IDLE;
                setColorFilter(null);
            }
        }
        if (state == IDLE) {
            super.draw(canvas);
            return;
        }
        float fraction = elapsed / DURATION;
        if (state == CLOSING) fraction = 1f - fraction;
        Rect bounds = getBounds();
        float hinge = bounds.top + bounds.height() * HINGE_HEIGHT;
        canvas.save();
        canvas.rotate(-30f * fraction, bounds.left + bounds.width() * HINGE_X, hinge);
        if (flap != null) canvas.drawBitmap(flap, bounds.left, bounds.top, bitmapPaint);
        else {
            canvas.clipRect(bounds.left, bounds.top, bounds.right, hinge);
            super.draw(canvas);
        }
        canvas.restore();
        canvas.save();
        canvas.clipRect(bounds.left, hinge, bounds.right, bounds.bottom);
        super.draw(canvas);
        canvas.restore();
        if (state == OPENING || state == CLOSING) invalidateSelf();
    }

    @Override protected void onBoundsChange(Rect bounds) {
        super.onBoundsChange(bounds);
        if (flap != null) flap.recycle();
        flap = com.alensw.b.h.b.a(bounds.width(), Math.round(bounds.height() * HINGE_HEIGHT), Bitmap.Config.ARGB_8888);
        if (flap != null) super.draw(new Canvas(flap));
    }
}
