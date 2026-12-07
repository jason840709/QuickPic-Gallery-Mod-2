package com.b.a;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Picture;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Raster cache for the recorded vector, preserving the original centering and filter behavior. */
public class l extends Drawable {
    public static final boolean c = true; // All supported Android releases can draw the bitmap cache.
    private final Picture picture;
    private final int intrinsicWidth, intrinsicHeight;
    private Bitmap bitmap;
    private Paint filterPaint;

    public l(Picture picture, int width, int height) {
        this.picture = picture;
        intrinsicWidth = width;
        intrinsicHeight = height;
    }

    public Picture a() { return picture; }

    @Override public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bitmap != null) {
            canvas.drawBitmap(bitmap, (bounds.left + bounds.right - bitmap.getWidth()) / 2f,
                (bounds.bottom + bounds.top - bitmap.getHeight()) / 2f, filterPaint);
            return;
        }
        canvas.save();
        canvas.clipRect(bounds);
        picture.draw(canvas);
        canvas.restore();
    }

    @Override public int getIntrinsicWidth() { return intrinsicWidth; }
    @Override public int getIntrinsicHeight() { return intrinsicHeight; }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }

    @Override protected void onBoundsChange(Rect bounds) {
        if (picture.getWidth() <= 0 || picture.getHeight() <= 0) return;
        float scale = Math.min((float) bounds.width() / picture.getWidth(), (float) bounds.height() / picture.getHeight());
        float scaledWidth = picture.getWidth() * scale, scaledHeight = picture.getHeight() * scale;
        int w = Math.round(scaledWidth), h = Math.round(scaledHeight);
        if (bitmap != null) {
            if (bitmap.getWidth() == w && bitmap.getHeight() == h) return;
            bitmap.recycle();
            bitmap = null;
        }
        if (w <= 0 || h <= 0) return;
        try {
            bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            canvas.scale(scale, scale);
            canvas.translate((w - scaledWidth) / 2f, (h - scaledHeight) / 2f);
            picture.draw(canvas);
        } catch (Throwable unavailable) { unavailable.printStackTrace(); }
    }

    @Override public void setColorFilter(ColorFilter filter) {
        if (filter == null) filterPaint = null;
        else {
            if (filterPaint == null) filterPaint = new Paint(6);
            filterPaint.setColorFilter(filter);
        }
        invalidateSelf();
    }

    @Override public void setAlpha(int alpha) { }
    @Override public void setDither(boolean dither) { }
    @Override public void setFilterBitmap(boolean filter) { }
}
