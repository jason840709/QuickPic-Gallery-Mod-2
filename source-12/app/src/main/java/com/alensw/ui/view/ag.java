package com.alensw.ui.view;
import android.graphics.RectF;
import android.view.animation.Transformation;

class ag extends bu {
    private final ImageGridView grid;
    private final float start, distance;

    ag(ImageGridView grid, boolean entering, boolean fade, RectF thumb, RectF target, float start, float distance) {
        super(entering,fade,thumb,target);
        this.grid=grid;
        this.start=start;
        this.distance=distance;
    }

    @Override protected void applyTransformation(float fraction, Transformation out) {
        ImageGridView.a(grid,start+distance*fraction);
        super.applyTransformation(fraction,out);
    }
}
