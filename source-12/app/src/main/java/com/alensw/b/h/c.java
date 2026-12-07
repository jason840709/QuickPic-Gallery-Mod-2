package com.alensw.b.h;

import com.alensw.b.c.f;
import com.alensw.jni.JniUtils;
import java.io.File;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.TimeZone;

/** Media metadata helper for image headers and orientation. Owns stream lifetimes and coordinates the decoder. */
public class c extends JniUtils {
    public static final SimpleDateFormat a=new SimpleDateFormat("yyyy:MM:dd HH:mm:ss");
    public static final SimpleDateFormat b=new SimpleDateFormat("yyyy:MM:dd HH:mm:ss");
    static { b.setTimeZone(TimeZone.getTimeZone("UTC")); }
    private int handle;

    public c() {}
    private c(int handle) { this.handle=handle; }
    public static int a(f file,int degrees,boolean absolute) {
        c session=null;
        try {
            session=a(file,false);
            if (session==null) return -1;
            int updated=(degrees+(absolute ? 0 : session.f())+360)%360;
            return session.a(updated) ? updated : -1;
        } catch (Throwable unavailable) { return -1; }
        finally { if (session!=null) session.a(); }
    }
    public static long a(String path) {
        c session=null;
        try {
            long modified=new File(path).lastModified();
            session=a(path,true);
            return session==null ? modified : session.a(modified);
        } catch (Throwable unavailable) { return 0; }
        finally { if (session!=null) session.a(); }
    }
    public static c a(f file,boolean readOnly) {
        int fd=exifOpenFD(file.c(),readOnly);
        return fd==0 ? null : new c(fd);
    }
    public static c a(String path,boolean readOnly) {
        f file=null;
        try {
            file=f.a(new File(path),readOnly);
            return a(file,readOnly);
        } catch (Throwable unavailable) { return null; }
        finally { if (file!=null) file.h(); }
    }
    public static Date a(String value,SimpleDateFormat format) {
        try { return format.parse(value,new ParsePosition(0)); }
        catch (Throwable invalid) { return null; }
    }
    public long a(long modified) {
        long gps=i(), local=h();
        if (gps!=0 && Math.abs(gps-modified)<=10000) return gps;
        if (local!=0 && Math.abs(local-modified)<=10000) return local;
        return gps!=0 ? gps : local!=0 ? local : modified;
    }
    private Object entry(int tag,boolean gps) {
        try { return exifGetValue(handle,tag,gps); } catch (Throwable ignored) { return null; }
    }
    public Integer a(int tag,boolean gps) {
        Object value=entry(tag,gps);
        return value instanceof Integer ? (Integer)value : null;
    }
    public Date a(int tag,SimpleDateFormat format) {
        String text=c(tag,false);
        return text==null ? null : a(text,format);
    }
    public void a() {
        if (handle!=0) {
            exifClose(handle);
            handle=0;
        }
    }
    public void a(k info,long modified) {
        info.a=exifGetInfo(handle,1);
        info.b=exifGetInfo(handle,2);
        info.c=d();
        info.h=exifGetInfo(handle,10)!=0;
        info.d=f();
        info.i=c();
        info.j=a(modified);
        info.k=o();
        info.l=c(272,false);
        info.m=c(270,false);
        info.n=j();
        info.o="image/jpeg";
    }

    public boolean a(int degrees) { return exifSetDegrees(handle,degrees); }
    public boolean a(f destination) {
        c other=a(destination,false);
        if (other==null) return false;
        try { return exifSaveTo(handle,other.handle); }
        finally { other.a(); }
    }
    public Double b(int tag,boolean gps) {
        Object value=entry(tag,gps);
        return value instanceof Double ? (Double)value : null;
    }
    public final boolean b() { return handle!=0; }
    public boolean b(f file,boolean readOnly) {
        a();
        handle=exifOpenFD(file.c(),readOnly);
        return handle!=0;
    }
    public String c(int tag,boolean gps) {
        Object value=entry(tag,gps);
        try {
            return value==null ? null : (value instanceof byte[] ? new String((byte[])value) : value.toString()).trim();
        } catch (Throwable invalid) { return null; }
    }
    public final boolean c() { return exifGetInfo(handle,11)!=0; }
    public final int d() { return exifGetInfo(handle,3); }
    public final long e() { return exifGetInfo(handle,1) | ((long)exifGetInfo(handle,2)<<32); }
    public final int f() { return exifGetInfo(handle,4); }
    @Override protected void finalize() { a(); }
    public byte[] g() {
        String software=c(305,false);
        return software!=null && software.startsWith("GIMP") ? null : exifGetThumbnail(handle);
    }
    protected long h() {
        Date date=a(36867,a);
        if (date==null) date=a(306,a);
        if (date==null) date=a(36868,a);
        return date==null ? 0L : date.getTime();
    }
    protected long i() {
        String date=c(29,true);
        if (date==null) return 0L;
        double[] time=exifGet3RealValue(handle,7,true);
        if (time==null) return 0L;
        for (int i=0;i<3;i++) if (time[i]<0 || time[i]>=24) return 0L;
        if (time[0]==0 && time[1]==0 && time[2]==0 && "0000:00:00".equals(date)) return 0L;
        Date parsed=a(date+" "+String.format("%d:%d:%d",(int)time[0],(int)time[1],(int)time[2]),b);
        return parsed==null ? 0L : Math.max(0L,parsed.getTime());
    }
    public String j() {
        StringBuilder text=new StringBuilder(128);
        for (String part : new String[]{l(),m(),k(),n()}) if (part!=null) text.append(part).append(' ');
        return text.length()==0 ? null : text.toString();
    }
    public String k() {
        Double seconds=b(33434,false);
        if (seconds==null) {
            Double apex=b(37377,false);
            if (apex==null) return null;
            seconds=1d/Math.exp(apex*Math.log(2d));
        }
        if (seconds<=.5) return String.format("1/%ds",(int)(1d/seconds+.5));
        return String.format(seconds<.01 ? "%6.4fs" : "%5.3fs",seconds);
    }
    public String l() {
        Double aperture=b(33437,false);
        if (aperture==null) {
            Double apex=b(37378,false);
            if (apex==null) apex=b(37381,false);
            if (apex==null) return null;
            aperture=Math.exp(apex*Math.log(2d)*.5);
        }
        int integer=aperture.intValue();
        return aperture==integer ? String.format("F/%d",integer) : String.format("F/%3.1f",aperture);
    }
    public String m() {
        Double focal=b(37386,false);
        return focal==null ? null : (int)(focal+.5)+"mm";
    }
    public String n() {
        Integer iso=a(34855,false);
        if (iso!=null && iso!=0) return "ISO-"+(iso<32 ? iso*200 : iso);
        Double sensitivity=b(41493,false);
        return sensitivity==null || sensitivity.intValue()==0 ? null : "ISO-"+sensitivity;
    }
    public float[] o() {
        double[] north=exifGet3RealValue(handle,2,true), east=exifGet3RealValue(handle,4,true);
        if (north==null || east==null) return null;
        String latRef=c(1,true), lonRef=c(3,true);
        double latitude=north[0]+north[1]/60d+north[2]/3600d;
        double longitude=east[2]/3600d+east[0]+east[1]/60d;
        if (latitude==0 && longitude==0 && latRef==null && lonRef==null) return null;
        return new float[]{(float)(latRef!=null && latRef.startsWith("S") ? -latitude : latitude),
                (float)(lonRef!=null && lonRef.startsWith("W") ? -longitude : longitude)};
    }
}
