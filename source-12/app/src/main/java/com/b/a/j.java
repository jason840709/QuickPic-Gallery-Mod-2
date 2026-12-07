package com.b.a;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import org.xml.sax.Attributes;

class j {
    private final float x;
    private float y;
    private final Paint fill, stroke;
    private final String baseline;
    private final StringBuilder text = new StringBuilder();
    private boolean receiving = true;

    public j(i renderer, Attributes attrs) {
        x = renderer.a("x", attrs, 0f);
        y = renderer.a("y", attrs, 0f);
        h style = new h(attrs);
        fill = renderer.fill(style) ? new Paint(renderer.fill) : null;
        stroke = renderer.stroke(style) ? new Paint(renderer.stroke) : null;
        if (fill != null) renderer.font(attrs, fill);
        if (stroke != null) renderer.font(attrs, stroke);
        baseline = d.a("alignment-baseline", attrs);
    }

    public void a(Canvas canvas) {
        String label = text.toString();
        if (fill != null) canvas.drawText(label, x, y, fill);
        if (stroke != null) canvas.drawText(label, x, y, stroke);
    }

    public void a(char[] chars, int start, int length) {
        if (!a()) return;
        text.append(chars, start, length);
        Paint paint = stroke == null ? fill : stroke;
        if (paint != null && ("middle".equals(baseline) || "top".equals(baseline))) {
            Rect bounds = new Rect();
            paint.getTextBounds(text.toString(), 0, text.length(), bounds);
            y += "middle".equals(baseline) ? -bounds.centerY() : bounds.height();
        }
    }

    public boolean a() { return receiving; }
    public void b() { receiving = false; }
}
