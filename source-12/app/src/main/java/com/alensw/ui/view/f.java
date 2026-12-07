package com.alensw.ui.view;
import android.view.animation.Animation;
import android.view.animation.Transformation;

final class f extends Animation {
    private final float start, delta, pivotX, pivotY;
    f(float start,float delta,float x,float y) {
        this.start=start;
        this.delta=delta;
        pivotX=x;
        pivotY=y;
    }
    @Override protected void applyTransformation(float fraction, Transformation out) {
        float scale=start+delta*fraction;
        out.getMatrix().setScale(scale,scale,pivotX,pivotY);
        out.setAlpha(scale);
    }
    @Override public boolean willChangeBounds() { return false; }
}
