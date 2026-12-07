package com.alensw.ui.view;
import android.graphics.Camera;
import android.graphics.Matrix;
import android.view.animation.Animation;
import android.view.animation.Transformation;

final class h extends Animation {
    private final float start,end,pivotX,pivotY;
    private final Camera camera;
    private final boolean entering;
    h(float start,float end,Camera camera,float x,float y,boolean entering) {
        this.start=start;
        this.end=end;
        this.camera=camera;
        pivotX=x;
        pivotY=y;
        this.entering=entering;
    }
    @Override protected void applyTransformation(float fraction, Transformation out) {
        Matrix matrix=out.getMatrix();
        camera.save();
        camera.rotateY(start+(end-start)*fraction);
        camera.getMatrix(matrix);
        camera.restore();
        matrix.preScale(.2f,.2f);
        matrix.postScale(5f,5f);
        matrix.preTranslate(-pivotX,-pivotY);
        matrix.postTranslate(pivotX,pivotY);
        out.setAlpha(entering ? (fraction<.5f ? 0f : fraction) : (fraction<=.5f ? 1f-fraction : 0f));
    }
    @Override public boolean willChangeBounds() { return false; }
}
