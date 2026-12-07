package com.alensw.ui.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.SweepGradient;
import android.util.AttributeSet;
import android.view.View;
import java.util.Arrays;

public class RadarView extends View {
    private float centerX, centerY, radius, angle;
    private SweepGradient gradient;
    private final int[] colors = new int[8];
    private final Matrix rotation = new Matrix();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public RadarView(Context context) { this(context, null); }
    public RadarView(Context context, AttributeSet attrs) {
        super(context, attrs);
        Arrays.fill(colors, 0, colors.length - 1, com.alensw.ui.activity.ao.d(context));
        colors[colors.length - 1] = -1;
    }
    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        centerX = w / 2f; centerY = h / 2f; radius = Math.min(w, h) / 2f;
        gradient = new SweepGradient(centerX, centerY, colors, null);
        paint.setShader(gradient);
        invalidate();
    }
    @Override protected void onDraw(Canvas canvas) {
        if (gradient == null) return;
        rotation.setRotate(angle, centerX, centerY);
        gradient.setLocalMatrix(rotation);
        canvas.drawCircle(centerX, centerY, radius, paint);
        angle += 3f;
        if (angle >= 360f) angle = 0f;
        postInvalidateOnAnimation();
    }
}
