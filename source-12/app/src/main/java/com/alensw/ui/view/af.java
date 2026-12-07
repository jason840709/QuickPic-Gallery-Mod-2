package com.alensw.ui.view;
import android.view.animation.Animation;
import android.view.animation.Transformation;

class af extends Animation {
    private final ImageGridView grid;
    private final float start, distance;

    af(ImageGridView grid, float start, float distance) {
        this.grid=grid;
        this.start=start;
        this.distance=distance;
    }

    @Override protected void applyTransformation(float fraction, Transformation out) {
        ImageGridView.a(grid,start+distance*fraction);
        out.setTransformationType(Transformation.TYPE_IDENTITY);
    }
    @Override public boolean willChangeBounds() { return false; }
}
