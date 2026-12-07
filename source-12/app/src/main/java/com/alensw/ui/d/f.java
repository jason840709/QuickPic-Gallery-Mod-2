package com.alensw.ui.d;

import android.graphics.Canvas;
import android.graphics.Paint;

/** Text icon sized and centered on the original 96-unit icon grid. */
public class f extends a {
    private final String label;
    private float x, baseline;

    public f(String label) { this.label = label; }

    @Override protected Object a(float width, float height) { a = 6f; return label; }

    @Override protected void a(Canvas canvas, Paint paint, float width, float height) {
        float size = (Math.min(width, height) / 96f) * 72f;
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(size);
        x = width / 2f;
        baseline = size / 2f + height / 2f - paint.descent() * 3f / 4f;
        canvas.translate(x, baseline);
    }

    @Override protected void b(Canvas canvas, Paint paint, float width, float height) {
        canvas.translate(-x, -baseline);
    }
}
