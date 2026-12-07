package com.alensw.b.h;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.shapes.Shape;
import java.io.ByteArrayOutputStream;

/** Bitmap picture payload with dimensions, flags and rotation. The wrapper owns the Android Bitmap and draws it using the supplied transforms. */
public class h extends l {
    private Bitmap bitmap;
    public final i b=new i();

    public h(int width,int height,int flags,int degrees) {
        b.a=width; b.b=height; b.c=flags; b.d=(degrees+360)%360;
    }
    public h(Bitmap bitmap) { this(bitmap,0,0); }
    public h(Bitmap bitmap,int flags,int degrees) {
        this(bitmap.getWidth(),bitmap.getHeight(),flags,degrees);
        this.bitmap=bitmap;
    }
    public static h a(int width,int height,Bitmap.Config config) {
        Bitmap image=com.alensw.b.h.b.a(width,height,config);
        return image==null ? null : new h(image);
    }
    public static h a(byte[] data,BitmapFactory.Options options) {
        try {
            Bitmap image=BitmapFactory.decodeByteArray(data,0,data.length,options);
            if (image!=null) return new h(image);
        } catch (Throwable unavailable) {}
        return null;
    }
    public static void a(Matrix matrix,float width,float height,float viewportW,float viewportH,int fit) {
        float sx=viewportW/width, sy=viewportH/height;
        if (fit==1) sx=sy=Math.min(sx,sy);
        else if (fit==2) sx=sy=Math.max(sx,sy);
        matrix.postScale(sx,sy);
        matrix.postTranslate((viewportW-sx*width)/2f,(viewportH-sy*height)/2f);
    }
    public h a(int width,int height,boolean fill,Bitmap.Config config) {
        if (!j()) return null;
        Matrix matrix=new Matrix();
        if (fill) a(matrix,width,height,2);
        else {
            int uprightW=g(), uprightH=h();
            float scale=Math.min((float)width/uprightW,(float)height/uprightH);
            float fitW=uprightW*scale, fitH=uprightH*scale;
            a(matrix,fitW,fitH,1);
            width=Math.round(fitW);
            height=Math.round(fitH);
        }
        Bitmap.Config desired=config!=null ? config : bitmap.getConfig();
        if (desired==null) desired=Bitmap.Config.RGB_565;
        Bitmap result=com.alensw.b.h.b.a(width,height,desired);
        if (result==null) return null;
        new Canvas(result).drawBitmap(bitmap,matrix,new Paint(6));
        return new h(result);
    }
    @Override protected void a() {
        Bitmap image=bitmap;
        bitmap=null;
        if (image!=null) a(image);
    }
    public void a(int columns,int rows,float scale,Shape stamp,Paint paint) {
        if (!j()) return;
        Bitmap source=bitmap;
        int width=source.getWidth(),height=source.getHeight();
        Bitmap destination=source.isMutable() ? source : com.alensw.b.h.b.a(width,height,source.getConfig());
        if (destination==null) return;
        Canvas canvas=new Canvas(destination);
        if (source!=destination) canvas.drawBitmap(source,0f,0f,null);
        float edge=Math.max(columns*scale,rows*scale);
        float x=(width-edge)/2f,y=(height-edge)/2f;
        canvas.translate(x,y);
        stamp.resize(edge,edge);
        stamp.draw(canvas,paint);
        canvas.translate(-x,-y);
        if (source!=destination) {
            source.recycle();
            bitmap=destination;
            b.a=width; b.b=height;
        }
    }
    protected void a(Bitmap image) { image.recycle(); }
    public void a(Canvas canvas,Rect raw,RectF destination,Paint paint) {
        if (j()) canvas.drawBitmap(bitmap,raw,destination,paint);
    }
    public void a(Matrix matrix) {
        matrix.reset();
        if (b.d!=0) {
            matrix.preTranslate(-(b.e ? b.a/2 : b.a)/2,-b.b/2);
            matrix.postRotate(b.d);
            matrix.postTranslate(g()/2,h()/2);
        }
    }
    public void a(Matrix matrix,float width,float height,int fit) {
        int w=g(), h=h();
        a(matrix);
        if (w>=0 && h>=0) a(matrix,w,h,width,height,fit);
    }
    public void a(Matrix matrix,RectF display) {
        display.set(0f,0f,b.a,b.b);
        matrix.mapRect(display);
        if (!b.e) return;
        switch (b.d) {
            case 0: display.right=display.left+display.width()/2f; break;
            case 90: display.bottom=display.top+display.height()/2f; break;
            case 180: display.left=display.right-display.width()/2f; break;
            case 270: display.top=display.bottom-display.height()/2f; break;
            default: break;
        }
    }
    public byte[] a(Bitmap.CompressFormat format,int quality) {
        try (ByteArrayOutputStream out=new ByteArrayOutputStream(8192)) {
            return bitmap.compress(format,quality,out) ? out.toByteArray() : null;
        } catch (Throwable unavailable) { return null; }
    }
    public int c(int delta) {
        b.d+=delta;
        if (b.d<0) b.d+=360;
        return b.d%=360;
    }
    public final Bitmap d() { return bitmap; }
    public final int e() { return b.a; }
    public final int f() { return b.b; }
    public final int g() { return b.d%180==0 ? (b.e ? b.a/2 : b.a) : b.b; }
    public final int h() { return b.d%180==0 ? b.b : (b.e ? b.a/2 : b.a); }
    public final boolean i() { return bitmap!=null && bitmap.hasAlpha() && bitmap.getConfig()==Bitmap.Config.ARGB_8888; }
    public final boolean j() { return bitmap!=null && !bitmap.isRecycled(); }
    public final boolean k() { return b.a<=0 || b.b<=0; }
    @Override public String toString() { return "("+g()+"x"+h()+"x"+b.d+'°'+(b.e ? "/2)" : ")"); }
}
