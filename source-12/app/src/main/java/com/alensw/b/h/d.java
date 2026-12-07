package com.alensw.b.h;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.util.Log;
import android.view.View;
import com.alensw.jni.AnimationFormats;
import com.alensw.jni.JniUtils;

/** Animated picture wrapper. Manages frame timing, the pixel buffers and invalidation; AnimationPlayback reflects the legacy handle and next-frame fields. */
public class d extends j {
    public static final boolean a=Build.VERSION.SDK_INT>=8
            && (Build.VERSION.SDK_INT<11 || Build.VERSION.SDK_INT>13);
    // AnimationPlayback reflects the original handle and next-frame fields.
    private int j;
    int k;
    private int duration, frameCount, pixelSample;
    private int displayed=-1;
    private int[] pixels;
    private int[] buffers;
    Handler handler;
    g worker;
    View view;

    public d(int handle,Uri uri,Handler handler,int width,int height,int[] pixels) {
        super(width,height,4,uri,"image/gif");
        pixelSample=JniUtils.gifGetImageWidth(handle)/width;
        this.pixels=pixels;
        initialize(handle,handler);
    }
    public d(int handle,Uri uri,Handler handler,Bitmap bitmap) {
        super(bitmap,4);
        i=uri;
        initialize(handle,handler);
    }
    public static d a(com.alensw.b.c.f file,Uri uri,Handler handler) {
        int handle=0;
        Bitmap bitmap=null;
        try {
            handle=JniUtils.gifOpenFD(file.c(),a);
            if (handle==0) return null;
            if (JniUtils.gifGetFrameCount(handle)<=1) throw new IllegalArgumentException("not animated");
            int width=JniUtils.gifGetImageWidth(handle), height=JniUtils.gifGetImageHeight(handle);
            int size=width*height;
            while (width>0 && height>0) {
                if (size<=com.alensw.b.h.b.d) {
                    if (a) {
                        bitmap=com.alensw.b.h.b.a(width,height,Bitmap.Config.ARGB_8888);
                        if (bitmap!=null) return new d(handle,uri,handler,bitmap);
                    } else {
                        int[] pixels=allocatePixels(size);
                        if (pixels!=null) return new d(handle,uri,handler,width,height,pixels);
                    }
                }
                width>>=1; height>>=1; size>>=2;
            }
            throw new OutOfMemoryError("animation bitmap");
        } catch (Throwable unavailable) {
            Log.e("GifMovie","load GIF: ",unavailable);
            if (bitmap!=null) bitmap.recycle();
            if (handle!=0) JniUtils.gifClose(handle);
            return null;
        }
    }
    private static int[] allocatePixels(int size) {
        try { return new int[size]; } catch (Throwable unavailable) { return null; }
    }
    private void initialize(int handle,Handler handler) {
        h=AnimationFormats.mimeForHandle(handle);
        duration=JniUtils.gifGetDuration(handle);
        frameCount=JniUtils.gifGetFrameCount(handle);
        int area=JniUtils.gifGetImageWidth(handle)*JniUtils.gifGetImageHeight(handle);
        buffers=new int[2];
        try {
            for (int i=0;i<2;i++) {
                buffers[i]=JniUtils.gifAllocBuffer(area);
                if (buffers[i]==0) throw new OutOfMemoryError("animation buffer");
            }
        } catch (Throwable failure) {
            freeBuffers();
            throw failure;
        }
        this.j=handle;
        this.handler=handler;
    }
    synchronized int decodeFrame(int frame,int buffer,int token) {
        return j!=0 && buffer!=0 && token==j ? JniUtils.gifDecodeFrame(j,frame,buffer) : 0;
    }
    synchronized boolean displayFrame(int frame,int buffer,int token) {
        if (j==0 || buffer==0 || token!=j) return false;
        try {
            if (a) return j() && JniUtils.gifDrawFrame(j,frame,buffer,d());
            return pixels!=null && JniUtils.gifDrawFrame2(j,frame,buffer,pixels,pixelSample);
        } catch (Throwable failure) {
            Log.e("GifMovie","draw frame: ",failure);
            return false;
        }
    }
    void displayed(int frame) { displayed=frame; }
    void advance() { if (++k>=frameCount) k=0; }
    private void freeBuffers() {
        for (int i=0;i<buffers.length;i++) {
            if (buffers[i]!=0) {
                JniUtils.gifFreeBuffer(buffers[i]);
                buffers[i]=0;
            }
        }
    }

    @Override protected void a() {
        super.a();
        a(false);
        synchronized (this) {
            freeBuffers();
            if (j!=0) {
                JniUtils.gifClose(j);
                j=0;
            }
        }
        frameCount=0;
        displayed=-1;
        pixels=null;
    }
    @Override public void a(Canvas canvas,Matrix matrix,j preview,Matrix previewMatrix,Paint paint,boolean fast) {
        if (displayed!=-1) {
            if (a && j()) {
                canvas.drawBitmap(d(),matrix,paint);
                return;
            }
            if (pixels!=null) {
                int saved=canvas.save();
                try {
                    canvas.concat(matrix);
                    canvas.drawBitmap(pixels,0,b.a,0,0,b.a,b.b,false,paint);
                    return;
                } catch (Throwable failure) {
                    Log.e("GifMovie","draw: "+failure);
                } finally {
                    canvas.restoreToCount(saved);
                }
            }
        }
        if (preview!=null && preview.j()) canvas.drawBitmap(preview.d(),previewMatrix,paint);
    }
    @Override public void a(boolean release) {
        view=null;
        if (worker!=null) {
            worker.onTaskCancelled();
            worker=null;
        }
    }
    @Override public boolean a(View view,Paint paint) {
        if (j==0) return false;
        this.view=view;
        JniUtils.gifSetBkColor(j,paint.getColor());
        if (worker!=null) worker.onTaskCancelled();
        worker=new g(this);
        c.a(worker);
        for (int buffer : buffers) worker.a(new f(this,buffer,j));
        return true;
    }
    @Override public long b() { return duration; }
    public synchronized boolean readerPrime() {
        if (j!=0 && buffers!=null && decodeFrame(0,buffers[0],j)>0 && displayFrame(0,buffers[0],j)) {
            displayed=0;
            return true;
        }
        return false;
    }
    @Override public boolean readerReady() { return j!=0 && displayed>=0; }
}
