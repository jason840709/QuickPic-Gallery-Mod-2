package io.github.jason840709.quickpic;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;

/** Wallpaper size preview. Reuses the activity's paint and rectangle. */
class bg extends Drawable {
    private final WallpaperActivity activity;
    private final int padding, line, intrinsic;
    private final Point dimensions;
    private final float typeSize;

    bg(WallpaperActivity activity, int padding, Point dimensions, float typeSize, int line, int intrinsic) {
        this.activity = activity;
        this.padding = padding;
        this.dimensions = dimensions;
        this.typeSize = typeSize;
        this.line = line;
        this.intrinsic = intrinsic;
    }

    @Override public void draw(Canvas canvas) {
        Paint paint = WallpaperActivity.a(activity);
        RectF frame = WallpaperActivity.b(activity);
        paint.setColor((activity.Y & 0xffffff) | 0xa0000000);
        frame.set(getBounds());
        frame.inset(padding, padding);
        float width = frame.width();
        frame.inset((width - dimensions.x * width / dimensions.y) / 2f, 0);
        paint.setTextSize(typeSize);
        paint.setTextAlign(Paint.Align.CENTER);
        canvas.drawText(dimensions.x + "x" + dimensions.y, frame.centerX(), frame.bottom - line * 2, paint);
        com.alensw.b.l.b.a(canvas, frame, line, paint);
    }

    @Override public int getIntrinsicWidth() { return intrinsic; }
    @Override public int getIntrinsicHeight() { return intrinsic; }
    @Override public int getOpacity() { return 0; }
    @Override public void setAlpha(int alpha) { }
    @Override public void setColorFilter(ColorFilter filter) { }
}
