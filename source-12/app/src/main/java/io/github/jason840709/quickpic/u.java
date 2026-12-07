package io.github.jason840709.quickpic;

import android.graphics.RectF;
import android.view.View;
import android.view.animation.Interpolator;

/** Lays out the original crop toolbar container. */
final class u extends com.alensw.ui.view.bt {
    private final q viewport;
    private final float start, delta, pivotX, pivotY, target;
    private float previous;
    u(q viewport, View view, Interpolator curve, float start, float delta, float pivotX, float pivotY, float target) {
        super(view, curve);
        this.viewport = viewport;
        this.start = start;
        this.delta = delta;
        this.pivotX = pivotX;
        this.pivotY = pivotY;
        this.target = target;
    }
    @Override public void a() {
        viewport.animating(true);
        previous = start;
    }
    @Override public void a(float fraction) { zoom(start + fraction * delta); }
    private void zoom(float scale) {
        viewport.animateSelection(scale, scale / previous, pivotX, pivotY);
        previous = scale;
    }
    @Override public void b() {
        viewport.animating(false);
        zoom(target);
        RectF box = viewport.selection;
        float dx = box.left < 0 ? -box.left : Math.min(0, viewport.viewportWidth() - box.right);
        float dy = box.top < 0 ? -box.top : Math.min(0, viewport.viewportHeight() - box.bottom);
        if (dx != 0 || dy != 0) {
            viewport.b(dx, dy);
            box.offset(dx, dy);
        }
        viewport.clampSelection();
    }
}
