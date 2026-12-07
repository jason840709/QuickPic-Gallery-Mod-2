package com.alensw.b.h;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.lang.reflect.Field;

/** Recycles decoder request options between the existing image workers. */
public class a extends BitmapFactory.Options {
    public static Bitmap.Config a=Bitmap.Config.ARGB_8888;
    private static final com.alensw.b.i.c POOL=new com.alensw.b.i.c(4);
    private static final Field NATIVE_ALLOC=nativeAllocField();
    public int b,c;
    public boolean d;
    protected boolean e;

    private static Field nativeAllocField() {
        try { return BitmapFactory.Options.class.getField("inNativeAlloc"); }
        catch (Throwable unavailable) { return null; }
    }

    public static void a(a options) {
        synchronized (POOL) { POOL.b(options); }
    }

    public static a e() {
        a options;
        synchronized (POOL) { options=(a)POOL.a(); }
        if (options==null) return new a();
        options.a();
        return options;
    }

    public void a() {
        mCancel=false;
        inDither=false;
        inJustDecodeBounds=false;
        inPreferredConfig=null;
        inSampleSize=1;
        outWidth=outHeight=0;
        outMimeType=null;
        b=c=0;
        d=e=false;
    }
    public void a(boolean useNative) {
        if (NATIVE_ALLOC!=null) {
            try { NATIVE_ALLOC.setBoolean(this,useNative); } catch (Throwable ignored) {}
        }
    }
    public void b() {
        inJustDecodeBounds=false;
        inSampleSize=1;
        inPreferredConfig=a;
    }
    public boolean c() { return outWidth<0 || outHeight<0; }
    public boolean d() {
        try { return NATIVE_ALLOC!=null && NATIVE_ALLOC.getBoolean(this); }
        catch (Throwable ignored) { return false; }
    }
    @Override public String toString() {
        return "("+outWidth+"x"+outHeight+"/"+inSampleSize+"x"+c+"°), type="+outMimeType+", cancel="+mCancel;
    }
}
