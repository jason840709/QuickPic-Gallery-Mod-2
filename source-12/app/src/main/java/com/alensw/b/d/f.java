package com.alensw.b.d;

import android.content.Context;

/** Disable remote reverse geocoding without changing EXIF coordinates or geo: links. */
public final class f {
    private static final f OFFLINE=new f();
    private f() {}
    public static f a(Context context) { return OFFLINE; }
    public static long a(float latitude,float longitude) {
        float north=(int)((latitude+90f)*500f)/500f;
        float east=(int)((longitude+180f)*1000f)/1000f;
        return (long)((north*2f*90f+east)*6378137f);
    }
    public String a(float latitude,float longitude,long key) { return null; }
    public boolean a(float latitude,float longitude,long key,g callback) { return false; }
    public void a(Runnable callback) { }
}
