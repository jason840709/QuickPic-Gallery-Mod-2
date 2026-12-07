package com.alensw.ui.d;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;

/** Playback controls drawn with the original proportions and outline. */
public class g extends a {
    public static final float[][] g = {{36.23f,30.41f}, {67.11f,48.24f}, {36.23f,66.07f}};
    public static final float[][] h = {{32.53f,32.53f}, {43.91f,32.53f}, {43.91f,63.47f}, {32.53f,63.47f}};
    public static final float[][] i = {{28,34}, {51,47}, {51,34}, {74,48}, {51,62}, {51,49}, {28,62}};
    public static final float[][] j = {{28.8f,67.2f}, {40,40}, {67.2f,28.8f}, {56,56}};
    public boolean l = true;
    private int symbol;

    public g(int symbol) { this.symbol = symbol; }

    @Override protected Object a(float width, float height) {
        float scale = Math.min(width, height) / 96f;
        float x = width / 2f, y = height / 2f, radius = 40f * scale;
        if (l) {
            k.addCircle(x, y, radius, Path.Direction.CW);
            k.addCircle(x, y, radius - 4f * scale, Path.Direction.CCW);
        }
        switch (symbol) {
            case 0: a(k, g, scale, true); break;
            case 1:
                a(k, h, scale, true);
                drawShifted(h, scale, 52.09f - h[0][0], false);
                break;
            case 2: a(k, i, scale, true); break;
            case 3: drawShifted(i, scale, 96f, true); break;
            case 4:
                a(k, j, scale, true);
                k.addCircle(x, y, 4f * scale, Path.Direction.CCW);
                break;
            default: break;
        }
        a = l ? 0f : 6f;
        return k;
    }

    private void drawShifted(float[][] points, float scale, float offset, boolean mirror) {
        for (int n = 0; n < points.length; n++) {
            float x = (mirror ? offset - points[n][0] : points[n][0] + offset) * scale;
            float y = points[n][1] * scale;
            if (n == 0) k.moveTo(x, y); else k.lineTo(x, y);
        }
        k.close();
    }

    public void a(int next) { if (symbol != next) { symbol = next; c = true; } }

    @Override protected void a(Canvas canvas, Paint paint, float width, float height) {
        if (!l) return;
        int color = paint.getColor();
        paint.setColor(0x60000000);
        canvas.drawCircle(width / 2f, height / 2f, Math.min(width, height) / 96f * 40f, paint);
        paint.setColor(color);
    }

    @Override protected void onResize(float width, float height) {
        if (!l) super.onResize(width, height);
    }
}
