package com.alensw.b.h;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.net.Uri;
import android.view.View;
import com.alensw.jni.EinkRender;
import com.alensw.jni.ReaderMode;
import java.util.Locale;

/** Picture payload and lifetime. Keeps the Android bitmap and transform metadata together. */
public class j extends h implements ReaderMode.Frame {
    protected static com.alensw.b.k.a c=new com.alensw.b.k.a(1,2,4,5);
    public int d;
    public String h;
    public Uri i;

    public j(int width,int height,int type,Uri uri,String mime) {
        super(width,height,0,0);
        assign(type,uri,mime);
    }
    public j(Bitmap image,int type) {
        super(image);
        assign(type,null,"image/bmp");
    }
    public j(Bitmap image,int type,Uri uri,a options) {
        super(image,options.b,options.c);
        assign(type,uri,options.outMimeType);
    }
    public j(Uri uri,a options) {
        super(options.outWidth,options.outHeight,options.b,options.c);
        assign(options.c() ? -1 : 0,uri,options.outMimeType);
    }
    private void assign(int type,Uri uri,String mime) {
        d=type;
        h=mime==null ? "image/bmp" : mime;
        i=uri==null ? Uri.EMPTY : uri;
        b.e=a(i.toString());
    }
    public static float a(float[] matrix) { return (float)Math.hypot(matrix[0],matrix[3]); }
    public static float b(float[] matrix) { return (float)Math.toDegrees(Math.atan2(matrix[3],matrix[4])); }
    public static String a(String path,boolean lowercase) {
        int dot=path==null ? -1 : path.lastIndexOf('.');
        if (dot==-1) return "";
        String extension=path.substring(dot+1);
        return lowercase ? extension.toLowerCase(Locale.ENGLISH) : extension;
    }
    public static boolean a(String path) { return "jps".equals(a(path,true)); }
    public static boolean b(String path) {
        String extension=a(path,true);
        return "jps".equals(extension) || "mpo".equals(extension);
    }
    public void a(int width,int height,Matrix matrix,RectF visible) {}
    public void a(Canvas canvas,Matrix matrix,j preview,Matrix previewMatrix,Paint paint,boolean fast) {
        if (j()) EinkRender.draw(canvas,d(),matrix,paint);
        else if (preview!=null && preview.j()) EinkRender.draw(canvas,preview.d(),previewMatrix,paint);
    }
    public void a(boolean release) {}
    public final boolean a(Uri uri) { return i==uri || i.equals(uri); }
    public boolean a(View view,Paint paint) { return true; }
    public long b() { return 0L; }
    public j c() { return (j)super.l(); }
    @Override public Object l() { return c(); }
    @Override public boolean readerReady() { return d==2 && j(); }
    @Override public void readerRelease() { m(); }
    @Override public Uri readerUri() { return i; }
    @Override public String toString() { return super.toString()+", type="+d+", duration="+b()+", uri="+i; }
}
