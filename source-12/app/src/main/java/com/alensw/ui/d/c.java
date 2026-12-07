package com.alensw.ui.d;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.shapes.Shape;

/** Polygon coordinates are expressed on the icon's original 96-unit grid. */
public class c extends Shape {
    protected final Path k = new Path();

    public static void a(Path path, float[][] points, float scale, boolean closed) {
        path.moveTo(points[0][0] * scale, points[0][1] * scale);
        for (int i = 1; i < points.length; i++)
            path.lineTo(points[i][0] * scale, points[i][1] * scale);
        if (closed) path.close();
    }

    @Override public void draw(Canvas canvas, Paint paint) { canvas.drawPath(k, paint); }
}
