package com.alensw.b.h;

import android.graphics.Bitmap;

/** Region cache item. A size-only item records that the region did not decode. */
class q extends h {
    protected final boolean a;
    protected final int c;

    public q(n owner,int key,int width,int height) {
        super(width,height,0,0);
        c=key;
        a=false;
    }
    public q(n owner,int key,Bitmap bitmap) {
        super(bitmap);
        c=key;
        a=bitmap.hasAlpha() && bitmap.getConfig()==Bitmap.Config.ARGB_8888;
    }
    @Override protected void a(Bitmap bitmap) { n.b(bitmap); }
    @Override public String toString() { return super.toString()+", tile="+m.e(c); }
}
