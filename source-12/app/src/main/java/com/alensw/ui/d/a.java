package com.alensw.ui.d;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Xfermode;

/** Antialiased icon shape with the original drop-shadow and bitmap reuse. */
public class a extends c {
    private static final int SHADOW = 0xa0000000;
    protected float a, b;
    protected boolean c;
    protected Bitmap d;
    protected final Paint e = new Paint(Paint.ANTI_ALIAS_FLAG);
    protected final PorterDuffXfermode f = new PorterDuffXfermode(PorterDuff.Mode.CLEAR);

    protected Object a(float width, float height) { return k; }

    protected void a(Canvas canvas, Paint base) {
        float width = getWidth(), height = getHeight(), scale = Math.min(width, height) / 96f;
        e.set(base);
        e.setAntiAlias(true);
        a(canvas, e, width, height);
        Object shape = a(width, height);
        float stroke = a * scale, blur = b * scale;
        if (blur > 0) e.setShadowLayer(blur, 0, 0, SHADOW);
        if (stroke > 0) {
            e.setColor(SHADOW);
            e.setStyle(Paint.Style.FILL_AND_STROKE);
            e.setStrokeCap(Paint.Cap.ROUND);
            e.setStrokeJoin(Paint.Join.ROUND);
            e.setStrokeWidth(stroke);
            a(canvas, shape, e);
            Xfermode mode = e.getXfermode();
            e.setStyle(Paint.Style.FILL);
            e.setXfermode(f);
            a(canvas, shape, e);
            e.setXfermode(mode);
        }
        e.setColor(base.getColor());
        e.setStyle(base.getStyle());
        a(canvas, shape, e);
        b(canvas, base, width, height);
        k.rewind();
    }

    protected void a(Canvas canvas, Paint paint, float width, float height) { }
    protected void b(Canvas canvas, Paint paint, float width, float height) { }

    protected void a(Canvas canvas, Object shape, Paint paint) {
        if (shape instanceof Path) canvas.drawPath((Path) shape, paint);
        else if (shape instanceof String) canvas.drawText((String) shape, 0f, 0f, paint);
    }

    @Override public void draw(Canvas canvas, Paint paint) {
        if (d == null) { a(canvas, paint); return; }
        if (c) {
            d.eraseColor(0);
            a(new Canvas(d), paint);
            c = false;
        }
        canvas.drawBitmap(d, 0f, 0f, null);
    }

    @Override protected void onResize(float width, float height) {
        int w = (int) width, h = (int) height;
        if (d == null || d.getWidth() != w || d.getHeight() != h) {
            if (d != null) d.recycle();
            try { d = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888); }
            catch (Throwable unavailable) { d = null; }
        }
        c = true;
    }
}
