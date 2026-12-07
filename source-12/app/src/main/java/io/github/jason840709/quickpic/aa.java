package io.github.jason840709.quickpic;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/** Mutable overlay for crop handles. Drawing and per-motion constraints stay in Java. */
final class aa {
    private static final int LEFT = 1, RIGHT = 2, TOP = 16, BOTTOM = 32, MOVE = 256;
    private static final int HORIZONTAL = LEFT | RIGHT, VERTICAL = TOP | BOTTOM;
    private final q viewport;
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    int handle;

    aa(q viewport) { this.viewport = viewport; }

    boolean active() { return handle != 0; }
    boolean resizing() { return (handle & (HORIZONTAL | VERTICAL)) != 0; }
    boolean moving() { return handle == MOVE; }

    void hitTest(float x, float y) {
        RectF box = viewport.selection;
        float touch = viewport.density() * 22f;
        boolean onX = x >= box.left - touch && x < box.right + touch;
        boolean onY = y >= box.top - touch && y < box.bottom + touch;
        int edges = 0;
        if (onY && Math.abs(box.left - x) < touch) edges |= LEFT;
        if (onY && Math.abs(box.right - x) < touch) edges |= RIGHT;
        if (onX && (Math.abs(box.top - y) < touch || (box.top <= y && y < viewport.insets.top + touch))) edges |= TOP;
        if (onX && (Math.abs(box.bottom - y) < touch || (y <= box.bottom
                && y >= viewport.viewportHeight() - viewport.insets.bottom - touch))) edges |= BOTTOM;
        handle = edges;
        if (edges != 0) return;
        for (int row = 0; row <= 2; row++) {
            for (int col = 1; col <= 2; col++) {
                float left = box.left + col * (box.width() / 3f) - touch;
                float top = box.top + row * (box.height() / 3f) - touch;
                if (x >= left && x < left + 2 * touch && y >= top && y < top + 2 * touch) {
                    handle = MOVE;
                    return;
                }
            }
        }
    }

    void resize(float dx, float dy) {
        RectF box = viewport.selection;
        float oldWidth = box.width(), oldHeight = box.height(), ratio = viewport.aspect;
        int horizontal = handle & HORIZONTAL, vertical = handle & VERTICAL;
        if (horizontal == LEFT) box.left += Math.max(dx, -box.left);
        if (horizontal == RIGHT) box.right += Math.min(dx, viewport.viewportWidth() - box.right);
        if (ratio != 0 && (horizontal == LEFT || horizontal == RIGHT)) {
            if (vertical == TOP) box.top = box.bottom - oldWidth / ratio;
            else box.bottom = box.top + oldWidth / ratio;
        } else {
            float maxHeight = ratio == 0 ? 0 : box.width() / ratio;
            if (vertical == TOP) box.top += Math.max(dy, -box.top);
            if (vertical == BOTTOM) box.bottom += Math.min(dy, viewport.viewportHeight() - box.bottom);
            if (ratio != 0 && (vertical == TOP || vertical == BOTTOM)) {
                box.right = box.left + oldHeight * ratio;
                float maxWidth = Math.min(viewport.imageBounds().width(), viewport.viewportWidth());
                if (box.width() >= maxWidth && box.height() > maxHeight) {
                    if (vertical == TOP) box.top = box.bottom - maxHeight;
                    else box.bottom = box.top + maxHeight;
                }
            }
        }
        float minWidth = viewport.density() * 56f, minHeight = ratio == 0 ? minWidth : minWidth / ratio;
        if (box.width() < minWidth) box.inset((box.width() - minWidth) / 2f, 0);
        if (box.height() < minHeight) box.inset(0, (box.height() - minHeight) / 2f);
    }

    void draw(Canvas canvas) {
        RectF box = viewport.selection;
        float width = viewport.viewportWidth(), height = viewport.viewportHeight();
        float stepX = box.width() / 3f, stepY = box.height() / 3f;
        paint.setARGB(128, 64, 64, 64);
        canvas.drawRect(0, 0, width, box.top, paint);
        canvas.drawRect(0, box.bottom, width, height, paint);
        canvas.drawRect(0, box.top, box.left, box.bottom, paint);
        canvas.drawRect(box.right, box.top, width, box.bottom, paint);
        paint.setColor(Color.WHITE);
        float border = 2f * viewport.density();
        box.inset(-border / 2f, -border / 2f);
        com.alensw.b.l.b.a(canvas, box, border, paint);
        box.inset(border / 2f, border / 2f);
        paint.setStrokeWidth(border);
        float corner = viewport.density() * 12f;
        triangle(box.left, box.top, corner, corner);
        triangle(box.right, box.top, -corner, corner);
        triangle(box.left, box.bottom, corner, -corner);
        triangle(box.right, box.bottom, -corner, -corner);
        canvas.drawPath(path, paint);
        path.reset();
        paint.setStrokeWidth((int) viewport.density());
        float x1 = box.left + stepX, x2 = box.right - stepX;
        float y1 = box.top + stepY, y2 = box.bottom - stepY;
        canvas.drawLine(x1, box.top, x1, box.bottom, paint);
        canvas.drawLine(x2, box.top, x2, box.bottom, paint);
        canvas.drawLine(box.left, y1, box.right, y1, paint);
        canvas.drawLine(box.left, y2, box.right, y2, paint);
        diamond(canvas, x1, y1);
        diamond(canvas, x2, y1);
        diamond(canvas, x1, y2);
        diamond(canvas, x2, y2);
    }

    private void triangle(float x, float y, float dx, float dy) {
        path.moveTo(x, y);
        path.lineTo(x + dx, y);
        path.lineTo(x, y + dy);
        path.close();
    }

    private void diamond(Canvas canvas, float x, float y) {
        float r = viewport.density() * 6f;
        path.moveTo(x - r, y);
        path.lineTo(x, y - r);
        path.lineTo(x + r, y);
        path.lineTo(x, y + r);
        path.close();
        canvas.drawPath(path, paint);
        path.reset();
    }
}
