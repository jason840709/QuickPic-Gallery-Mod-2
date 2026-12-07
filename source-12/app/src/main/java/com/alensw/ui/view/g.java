package com.alensw.ui.view;
import android.graphics.Camera;
import android.graphics.Matrix;
import android.view.animation.Animation;
import android.view.animation.Transformation;

final class g extends Animation {
    private final float start, end, radius, pivotX, pivotY;
    private final Camera camera;
    private final boolean entering;
    g(float start,float end,Camera camera,float radius,float x,float y,boolean entering) {
        this.start=start;
        this.end=end;
        this.camera=camera;
        this.radius=radius;
        pivotX=x;
        pivotY=y;
        this.entering=entering;
    }
    @Override protected void applyTransformation(float fraction, Transformation out) {
        float angle=start+(end-start)*fraction;
        float radians=(float)((Math.PI*angle)/180d);
        Matrix matrix=out.getMatrix();
        camera.save();
        camera.translate((float)Math.sin(radians)*radius,0f,(1f-(float)Math.cos(radians))*radius);
        camera.rotateY(angle);
        camera.getMatrix(matrix);
        camera.restore();
        matrix.preTranslate(-pivotX,-pivotY);
        matrix.postTranslate(pivotX,pivotY);
        out.setAlpha(entering ? Math.max(0f,(fraction-.25f)/.75f) : Math.max(0f,(.75f-fraction)/.75f));
    }
    @Override public boolean willChangeBounds() { return false; }
}
