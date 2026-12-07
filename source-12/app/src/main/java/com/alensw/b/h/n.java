package com.alensw.b.h;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapRegionDecoder;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.View;

/** Tile-backed large-image picture. Owns BitmapRegionDecoder, region cache and the Android redraw lifecycle. */
public class n extends j {
    public static final boolean a=Build.VERSION.SDK_INT>=14;
    public static final boolean j=Build.VERSION.SDK_INT>=16;
    private static int cacheSize=64;
    private static com.alensw.b.i.a pool;
    private final BitmapRegionDecoder decoder;
    private p worker;
    View view;
    private final o cache;
    private Paint backdrop;
    volatile int level=1;
    private int coarsestLevel=1;
    final Rect visible=new Rect();
    private final RectF viewport=new RectF();
    private final Matrix tileMatrix=new Matrix();
    private final Matrix inverse=new Matrix();
    private final float[] values=new float[9];

    public n(BitmapRegionDecoder decoder,Uri uri,String mime,Handler handler) {
        super(decoder.getWidth(),decoder.getHeight(),3,uri,mime);
        this.decoder=decoder;
        cache=new o(this,cacheSize);
    }
    public static int a(float scale,float step) {
        int level=0;
        while (scale>(1<<(level+1))*step && level<256) level++;
        return level;
    }
    public static n a(com.alensw.b.c.f file,Uri uri,String mime,Handler handler) {
        BitmapRegionDecoder decoder=null;
        try { decoder=BitmapRegionDecoder.newInstance(file.b(),false); }
        catch (Throwable failure) { Log.e("TilePicture","load fd decoder: "+file.g()+", "+failure); }
        if (decoder==null) {
            try { decoder=BitmapRegionDecoder.newInstance(file.d(),false); }
            catch (Throwable failure) { Log.e("TilePicture","load fn decoder: "+file.d()+", "+failure); }
        }
        return decoder==null ? null : new n(decoder,uri,mime,handler);
    }
    public static void a(Context context,int edge) {
        m.a=edge>=1440 ? 9 : edge>=480 ? 8 : 7;
        m.b=1<<m.a;
        DisplayMetrics metrics=context.getResources().getDisplayMetrics();
        int visible=Math.round((float)metrics.heightPixels*metrics.widthPixels/m.b/m.b);
        cacheSize=(com.alensw.b.h.b.d/(m.b*m.b))-visible;
        pool=new com.alensw.b.i.a(j ? visible : 1,m.b,m.b,Bitmap.Config.ARGB_8888);
    }
    private q findTile(int key,int maximum) {
        int x=m.c(key),y=m.d(key);
        for (int level=m.a(key);level<=maximum;) {
            q tile=a(key);
            if (tile!=null) return tile;
            int shift=m.a+(++level);
            key=m.a((x>>shift)<<shift,(y>>shift)<<shift,level);
        }
        return null;
    }
    boolean decodeTile(int key,Rect region,a options) {
        options.inSampleSize=m.b(key);
        Bitmap result=a(region,options);
        if (result==null) {
            if (options.mCancel) return false;
            if (options.c()) Log.e("TilePicture","decoder tile: "+m.e(key));
        }
        cache.a(Integer.valueOf(key),result==null ? new q(this,key,m.b,m.b) : new q(this,key,result));
        return true;
    }
    private Bitmap decodeRegion(Rect rect,a options) {
        try {
            options.inPreferredConfig=Bitmap.Config.ARGB_8888;
            synchronized (decoder) {
                return decoder.isRecycled() ? null : decoder.decodeRegion(rect,options);
            }
        } catch (Throwable failure) {
            Log.e("TilePicture","decode region: "+rect+", scale="+options.inSampleSize+", "+failure);
            return null;
        }
    }
    public static void b(Bitmap bitmap) {
        if (j) pool.b(bitmap);
        else if (bitmap!=null) bitmap.recycle();
    }
    public static Bitmap o() { return pool.a(m.b,m.b,Bitmap.Config.ARGB_8888); }
    public Bitmap a(Rect tile,a options) {
        if (!j) {
            tile.right=Math.min(tile.right,b.a);
            tile.bottom=Math.min(tile.bottom,b.b);
            return com.alensw.b.h.b.a(decodeRegion(tile,options));
        }
        Bitmap reuse=o();
        if (reuse==null) {
            Log.e("TilePicture","create bitmap out of memory");
            return null;
        }
        boolean partial=tile.right>b.a || tile.bottom>b.b;
        tile.right=Math.min(tile.right,b.a);
        tile.bottom=Math.min(tile.bottom,b.b);
        if (partial) {
            try { reuse.eraseColor(0); } catch (Throwable ignored) {}
        }
        options.inBitmap=reuse;
        Bitmap result=decodeRegion(tile,options);
        options.inBitmap=null;
        if (result==reuse) return result;
        b(reuse);
        if (result==null) return null;
        Log.w("TilePicture","decoder create bitmap: "+tile);
        return com.alensw.b.h.b.a(result);
    }
    public q a(int key) {
        q tile=(q)cache.b(Integer.valueOf(key));
        return tile==null ? null : (q)tile.l();
    }
    @Override protected void a() {
        super.a();
        a(true);
        synchronized (decoder) { decoder.recycle(); }
    }
    @Override public void a(int width,int height,Matrix image,RectF displayed) {
        viewport.set(0,0,width,height);
        if (!viewport.intersect(displayed)) {
            synchronized (visible) { visible.setEmpty(); }
            return;
        }
        image.getValues(values);
        int next=a(1f/com.alensw.b.h.j.a(values),.85f);
        if (coarsestLevel<next) coarsestLevel=next;
        image.invert(inverse);
        inverse.mapRect(viewport);
        int shift=m.a+next;
        int left=(Math.max((int)Math.floor(viewport.left),0)>>shift)<<shift;
        int top=(Math.max((int)Math.floor(viewport.top),0)>>shift)<<shift;
        int right=Math.min((int)Math.ceil(viewport.right),b.a);
        int bottom=Math.min((int)Math.ceil(viewport.bottom),b.b);
        synchronized (visible) {
            level=next;
            visible.set(left,top,right,bottom);
        }
    }
    @Override public void a(Canvas canvas,Matrix image,j preview,Matrix previewMatrix,Paint paint,boolean fast) {
        if (preview==null || !preview.j()) {
            Log.w("TilePicture","draw without preview: "+i);
            return;
        }
        int type=preview.b.c;
        Paint base=backdrop;
        boolean drawBackdrop=type!=3 && type!=1 && base!=null;
        if (drawBackdrop && preview.i()) {
            int save=canvas.save();
            canvas.concat(previewMatrix);
            canvas.drawRect(0,0,preview.e(),preview.f(),base);
            canvas.restoreToCount(save);
        }
        canvas.drawBitmap(preview.d(),previewMatrix,paint);

        int requested=level, maximum=Math.min(requested+1,coarsestLevel);
        int edge=m.b<<requested;
        p queue=worker;
        int left=visible.left, top=visible.top, right=visible.right, bottom=visible.bottom;
        int budget=fast || view==null ? 1 : Math.max(right-left,bottom-top)>>(m.a+requested);
        for (int y=top;y<bottom;y+=edge) {
            for (int x=left;x<right;x+=edge) {
                int key=m.a(x,y,requested);
                q tile=findTile(key,maximum);
                int decoded=tile==null ? -1 : tile.c;
                if (tile!=null) {
                    Bitmap ready=tile.d();
                    if (ready!=null && !ready.isRecycled()) {
                        int sample=m.b(decoded), rawX=m.c(decoded), rawY=m.d(decoded);
                        tileMatrix.setScale(sample,sample);
                        tileMatrix.postTranslate(rawX,rawY);
                        tileMatrix.postConcat(image);
                        if (drawBackdrop && tile.a) {
                            int save=canvas.save();
                            canvas.concat(tileMatrix);
                            canvas.drawRect(0,0,Math.min(right-rawX,m.b),Math.min(bottom-rawY,m.b),base);
                            canvas.drawBitmap(ready,0,0,paint);
                            canvas.restoreToCount(save);
                        } else canvas.drawBitmap(ready,tileMatrix,paint);
                    }
                    tile.m();
                }
                if (budget>0 && decoded!=key && queue!=null && queue.a(key)) budget--;
            }
        }
    }
    @Override public void a(boolean release) {
        synchronized (visible) { visible.setEmpty(); }
        view=null;
        if (worker!=null) {
            worker.onTaskCancelled();
            worker=null;
        }
        if (release) cache.c();
    }
    @Override public boolean a(View view,Paint paint) {
        this.view=view;
        backdrop=paint;
        if (worker!=null) worker.onTaskCancelled();
        worker=new p(this);
        c.a(worker);
        return true;
    }
}
