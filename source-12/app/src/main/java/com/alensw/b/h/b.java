package com.alensw.b.h;

import android.app.ActivityManager;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Bitmap.Config;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.media.MediaMetadataRetriever;
import android.media.ThumbnailUtils;
import android.provider.MediaStore;
import android.util.Log;
import com.alensw.b.c.f;

/** Bitmap allocation and decoding helpers. Retain recycling, scaling and allocation-failure handling in Java. */
public class b {
    private static final String TAG="BitmapUtils";
    public static boolean a;
    public static int b,c,d;

    public static int a(int pixels,int limit) {
        int sample=1;
        while (pixels/(sample*sample)>limit) sample=sample<8 ? sample*2 : sample+8;
        return sample;
    }

    public static int a(int width,int height,boolean fill,int edge) {
        int factor=(fill ? Math.min(width,height) : Math.max(width,height))/edge;
        if (factor<=1) return 1;
        return factor<=8 ? Integer.highestOneBit(factor) : (factor/8)*8;
    }

    public static Bitmap a(int width,int height,Config config) {
        try {
            return Bitmap.createBitmap(width,height,config!=null ? config : com.alensw.b.h.a.a);
        } catch (OutOfMemoryError failure) {
            if (config==null && com.alensw.b.h.a.a==Config.ARGB_8888) return a(width,height,Config.RGB_565);
            Log.e(TAG,"create bitmap: "+failure);
        } catch (Throwable failure) { Log.e(TAG,"create bitmap: "+failure); }
        return null;
    }

    public static Bitmap a(Bitmap bitmap) {
        if (bitmap==null || bitmap.getConfig()!=null) return bitmap;
        try {
            Bitmap converted=bitmap.copy(Config.ARGB_8888,false);
            bitmap.recycle();
            return converted;
        } catch (Throwable failure) {
            Log.e(TAG,"create GLCompatible: "+failure);
            return bitmap;
        }
    }

    public static Bitmap a(Bitmap bitmap,float scale) {
        Config config=com.alensw.b.h.a.a;
        Bitmap resized=null;
        while (resized==null) {
            try {
                resized=Bitmap.createBitmap(Math.round(bitmap.getWidth()*scale),Math.round(bitmap.getHeight()*scale),config);
                Canvas canvas=new Canvas(resized);
                canvas.scale(scale,scale);
                canvas.drawBitmap(bitmap,0f,0f,new Paint(6));
                return resized;
            } catch (OutOfMemoryError failure) {
                if (config!=Config.ARGB_8888) break;
                config=Config.RGB_565;
            } catch (Throwable failure) {
                Log.e(TAG,"create scaled: "+failure);
                return null;
            }
        }
        return null;
    }

    public static Bitmap a(f file) {
        if (file.a()) {
            try { return ThumbnailUtils.createVideoThumbnail(file.d(),MediaStore.Video.Thumbnails.MINI_KIND); }
            catch (Throwable failure) { Log.e(TAG,"video thumb:"+failure); return null; }
        }
        MediaMetadataRetriever retriever=new MediaMetadataRetriever();
        try {
            retriever.setDataSource(file.b());
            return retriever.getFrameAtTime(-1L);
        } catch (Throwable failure) {
            Log.e(TAG,"video thumb:"+failure);
            return null;
        } finally {
            try { retriever.release(); } catch (Throwable ignored) {}
        }
    }

    private static Config bitmapConfig(int pixels) {
        return a || pixels<=d ? Config.ARGB_8888 : Config.RGB_565;
    }

    public static Bitmap a(f file,int limit,a options) {
        final int pixels=options.outHeight*options.outWidth;
        int sampledPixels;
        if (options.d()) {
            options.inSampleSize=a(pixels,b*1000000);
            options.inPreferredConfig=Config.ARGB_8888;
            sampledPixels=pixels;
        } else {
            options.inSampleSize=limit>0 ? a(pixels,limit) : (pixels>c ? 2 : 1);
            sampledPixels=pixels/(options.inSampleSize*options.inSampleSize);
            options.inPreferredConfig=bitmapConfig(sampledPixels);
        }
        while (!options.mCancel) {
            try { return a(file,options); }
            catch (OutOfMemoryError failure) {
                if (sampledPixels>=c) {
                    options.inSampleSize*=2;
                    sampledPixels=pixels/(options.inSampleSize*options.inSampleSize);
                    options.inPreferredConfig=bitmapConfig(sampledPixels);
                } else if (!a && options.inPreferredConfig==Config.ARGB_8888) {
                    options.inPreferredConfig=Config.RGB_565;
                } else {
                    if (options.inSampleSize>=32) return null;
                    options.inSampleSize*=2;
                }
            } catch (Throwable failure) {
                Log.e(TAG,"load bitmap: "+failure);
                return null;
            }
        }
        return null;
    }

    public static Bitmap a(f file,a options) throws java.io.FileNotFoundException {
        Bitmap decoded=null;
        if (!options.e) {
            decoded=BitmapFactory.decodeFileDescriptor(file.b(),null,options);
            if (decoded==null && !options.inJustDecodeBounds && !options.mCancel) {
                options.e=true;
                Log.e(TAG,"decode fd error!");
            }
        }
        if (decoded==null && !options.inJustDecodeBounds && options.e && file.a())
            return BitmapFactory.decodeFile(file.d(),options);
        return decoded;
    }

    public static Bitmap a(f file,boolean fill,int edge,a options) {
        int width=options.outWidth,height=options.outHeight;
        float ratio=(float)width/height;
        int area=edge*edge;
        options.inSampleSize=ratio<=.5f || ratio>=2f
                ? a(width*height,(fill ? (area*4)/3 : (area*3)/4)*3)
                : a(width,height,fill,edge);
        options.inJustDecodeBounds=false;
        options.inPreferredConfig=com.alensw.b.h.a.a;
        while (!options.mCancel) {
            try { return a(file,options); }
            catch (OutOfMemoryError failure) {
                if (options.inPreferredConfig==Config.ARGB_8888) {
                    options.inPreferredConfig=Config.RGB_565;
                } else {
                    if (edge<1920) break;
                    edge/=2;
                    options.inSampleSize*=2;
                    options.inPreferredConfig=com.alensw.b.h.a.a;
                }
            } catch (Throwable failure) {
                Log.e(TAG,"load thumbnail: "+file.g()+", "+width+"x"+height+"/"+options.inSampleSize+", "+failure);
                break;
            }
        }
        return null;
    }

    public static Bitmap a(c exif,int minPixels,a options) {
        try {
            byte[] preview=exif.g();
            if (preview==null || options.mCancel) return null;
            options.inJustDecodeBounds=true;
            BitmapFactory.decodeByteArray(preview,0,preview.length,options);
            options.inJustDecodeBounds=false;
            if (options.mCancel || options.c() || options.outWidth*options.outHeight<minPixels) return null;
            long dimensions=exif.e();
            if (!a((int)(dimensions&0x7fffffffL),(int)((dimensions>>32)&0x7fffffffL),
                    options.outWidth,options.outHeight,exif.f())) return null;
            options.b();
            return BitmapFactory.decodeByteArray(preview,0,preview.length,options);
        } catch (Throwable failure) { Log.e(TAG,"load exif: "+failure); return null; }
    }
    public static void a(Context context) {
        b=((ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryClass();
        c=(int)(Math.max(b/3f,4f)*1000000f);
        d=(int)(Math.max(b/8f,b<24 ? 2f : 3.2f)*1000000f);
        com.alensw.b.h.a.a=b>=32 ? Config.ARGB_8888 : Config.RGB_565;
    }
    public static boolean a(int w1,int h1,int w2,int h2,int degrees) { return degrees==0 && w1*h2==h1*w2; }
    public static boolean b(f file,a options) {
        try {
            options.inJustDecodeBounds=true;
            a(file,options);
            options.inJustDecodeBounds=false;
            return options.outWidth>0 && options.outHeight>0;
        } catch (Throwable failure) {
            Log.e(TAG,"get size: "+failure);
            options.inJustDecodeBounds=false;
            options.outWidth=options.outHeight=-1;
            return false;
        }
    }
}
