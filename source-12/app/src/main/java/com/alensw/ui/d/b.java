package com.alensw.ui.d;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Battery icon and its level fill. */
public class b extends a {
    public static final float[][] g = {{8,38}, {14,38}, {14,26}, {88,26}, {88,70}, {14,70}, {14,58}, {8,58}};
    protected boolean h;
    protected int i;
    protected RectF j = new RectF();

    @Override protected Object a(float width, float height) {
        float scale = Math.min(width, height) / 96f, border = 6 * scale;
        a(k, g, scale, true);
        j.set(g[2][0] * scale, g[2][1] * scale, g[4][0] * scale, g[4][1] * scale);
        j.inset(border, border);
        k.addRect(j, Path.Direction.CCW);
        j.inset(border / 2f, border / 2f);
        return k;
    }

    public void a(int level, boolean charging) { i = level; h = charging; c = true; }

    @Override protected void b(Canvas canvas, Paint paint, float width, float height) {
        j.left = j.right - j.width() * i / 100f;
        int color = paint.getColor();
        if (h) paint.setColor(-1727987968);
        canvas.drawRect(j, paint);
        paint.setColor(color);
    }
}
