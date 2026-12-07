package com.alensw.ui.view;

import android.graphics.Matrix;
import android.graphics.RectF;
import android.view.animation.Animation;
import android.view.animation.Transformation;

/** Scales between a grid thumbnail and the reader, optionally with a crossfade. */
public class bu extends Animation {
    private final boolean entering, fade;
    private final RectF thumbnail;
    private float scaleStart, scaleDelta, pivotX, pivotY, startX, startY, deltaX, deltaY;
    private float cropFraction;
    private boolean hasTarget;

    public bu(boolean entering, boolean fade, RectF thumbnail, RectF target) {
        this.entering=entering;
        this.fade=fade;
        this.thumbnail=thumbnail;
        if (target != null) a(target,null);
    }

    public boolean a(RectF target, RectF clipped) {
        float width=target.width(), height=target.height();
        float thumbWidth=thumbnail.width(), thumbHeight=thumbnail.height();
        float fill=Math.max(thumbWidth/width,thumbHeight/height);
        scaleStart=entering ? fill : 1f;
        scaleDelta=(entering ? 1f : fill)-scaleStart;
        RectF from=entering ? thumbnail : target;
        RectF to=entering ? target : thumbnail;
        pivotX=target.centerX();
        pivotY=target.centerY();
        deltaX=to.centerX()-from.centerX();
        deltaY=to.centerY()-from.centerY();
        startX=entering ? -deltaX : 0f;
        startY=entering ? -deltaY : 0f;
        hasTarget=true;
        if (clipped==null) return false;
        float cropWidth=thumbWidth/fill, cropHeight=thumbHeight/fill;
        clipped.set(target);
        if (width>cropWidth) {
            clipped.inset(((width-cropWidth)/2f)*(1f-cropFraction),0f);
            return true;
        }
        if (height>cropHeight) {
            clipped.inset(0f,((height-cropHeight)/2f)*(1f-cropFraction));
            return true;
        }
        return false;
    }

    @Override protected void applyTransformation(float fraction, Transformation out) {
        cropFraction=entering ? fraction : 1f-fraction;
        if (!hasTarget) {
            out.setAlpha(entering ? 0f : 255f);
            out.setTransformationType(Transformation.TYPE_ALPHA);
            return;
        }
        Matrix matrix=out.getMatrix();
        float scale=scaleStart+scaleDelta*fraction;
        matrix.setScale(scale,scale,pivotX,pivotY);
        matrix.postTranslate(startX+deltaX*fraction,startY+deltaY*fraction);
        if (fade) out.setAlpha(cropFraction);
        else out.setTransformationType(Transformation.TYPE_MATRIX);
    }

    @Override public boolean willChangeBounds() { return false; }
}
