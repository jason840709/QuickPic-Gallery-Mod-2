package android.support.a.a;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;

/** Original QuickPic line lengths, stroke and hamburger-to-arrow interpolation. */
public class m extends Drawable {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final float density;
    private float progress;
    private boolean mirrored;

    public m(Context context) {
        density=context.getResources().getDisplayMetrics().density;
        TypedValue color=new TypedValue();
        int foreground=0xff000000;
        if(context.getTheme().resolveAttribute(android.R.attr.textColorPrimary,color,true))
            foreground=color.resourceId!=0 ? context.getResources().getColor(color.resourceId) : color.data;
        paint.setColor(foreground);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeCap(Paint.Cap.SQUARE);
        paint.setStrokeWidth(2*density);
    }
    public void a(int color) { paint.setColor(color);invalidateSelf(); }
    protected void a(boolean reverse) { mirrored=reverse; }
    protected boolean a() { return false; }
    public int b() { return paint.getColor(); }
    public void b(float progress) { this.progress=progress;invalidateSelf(); }
    private float lerp(float from,float to) { return from+(to-from)*progress; }
    @Override public void draw(Canvas canvas) {
        Rect bounds=getBounds();
        boolean rtl=a();
        float length=lerp(18*density,11.31f*density);
        float bar=lerp(18*density,16*density);
        float cut=lerp(0,density);
        float angle=lerp(0,(float)Math.toRadians(45));
        float gap=lerp(3.2f*density+2*density,0);
        float x=-bar/2;
        float dx=Math.round(length*Math.cos(angle)),dy=Math.round(length*Math.sin(angle));
        path.rewind();
        path.moveTo(x+cut,0);path.rLineTo(bar-cut,0);
        path.moveTo(x,gap);path.rLineTo(dx,dy);
        path.moveTo(x,-gap);path.rLineTo(dx,-dy);
        path.moveTo(0,0);path.close();
        float rotation=rtl ? lerp(0,180) : lerp(-180,0);
        canvas.save();
        canvas.translate(bounds.centerX(),bounds.centerY());
        canvas.rotate((mirrored^rtl)?-rotation:rotation);
        canvas.drawPath(path,paint);
        canvas.restore();
    }
    @Override public int getIntrinsicWidth() { return (int)(24*density); }
    @Override public int getIntrinsicHeight() { return getIntrinsicWidth(); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public boolean isAutoMirrored() { return true; }
    @Override public void setAlpha(int alpha) { paint.setAlpha(alpha);invalidateSelf(); }
    @Override public void setColorFilter(ColorFilter filter) { paint.setColorFilter(filter);invalidateSelf(); }
}
