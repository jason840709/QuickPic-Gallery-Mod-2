package com.alensw.ui.view;
import android.view.animation.Animation;
import android.view.animation.Transformation;

final class i extends Animation {
    private final boolean entering;
    private final int width;
    i(boolean entering,int width) {
        this.entering=entering;
        this.width=width;
    }
    @Override protected void applyTransformation(float fraction, Transformation out) {
        out.getMatrix().setTranslate((entering ? 1f-fraction : -fraction)*width,0f);
        out.setTransformationType(Transformation.TYPE_MATRIX);
    }
    @Override public boolean willChangeBounds() { return false; }
}
