package com.alensw.ui.d;

import android.graphics.Path;
import android.graphics.RectF;

/** Zoom-in/out outline and glyph. */
public class h extends a {
    private static final float COS = (float) Math.cos(Math.toRadians(52));
    private static final float SIN = (float) Math.sin(Math.toRadians(52));
    private final boolean plus;
    private final RectF oval = new RectF();

    public h(boolean plus) { this.plus = plus; }

    @Override protected Object a(float width, float height) {
        float scale = Math.min(width, height) / 96f;
        float center = 44 * scale, radius = 32 * scale, arm = 16 * scale;
        float ring = 5 * scale, halfLine = 2 * scale;
        k.addCircle(center, center, radius - ring, Path.Direction.CCW);
        float low = center - radius, high = low + 2 * radius;
        oval.set(low, low, high, high);
        float x = COS * radius + center, y = SIN * radius + center;
        k.moveTo(x, y);
        k.arcTo(oval, 52f, 346f);
        x += 2 * ring; y += 2 * ring;
        k.lineTo(y, x);
        k.lineTo(x, y);
        k.close();
        if (plus) {
            k.moveTo(center - arm, center - halfLine);
            for (int i = 1; i < 12; i++) {
                int n = i % 6;
                float dx = (n < 3 ? -1 : 1) * (n == 0 || n == 5 ? arm : halfLine);
                float dy = -(n == 2 || n == 3 ? arm : halfLine);
                int side = i < 6 ? 1 : -1;
                k.lineTo(side * dx + center, side * dy + center);
            }
            k.close();
        } else {
            float left = center - arm, top = center - halfLine;
            k.addRect(left, top, left + 2 * arm, top + 2 * halfLine, Path.Direction.CW);
        }
        a = 6f;
        return k;
    }
}
