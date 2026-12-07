// SPDX-License-Identifier: MIT
package com.alensw.jni;

import java.io.IOException;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import java.util.ArrayList;

/** Android decoder and compositor for the validated Rust RIFF/ANMF metadata.
 * Limits match the existing GIF backend. Tiny delays use its <=10ms/100ms policy.
 * This class owns its input bytes; callers must not mutate them after parsing.
 */
final class WebPAnimation {
    static final int MAX_BYTES = 64 * 1024 * 1024;
    static final int MAX_PIXELS = 16 * 1024 * 1024;
    static final int MAX_FRAMES = 10000;
    final int width, height, background, loopCount, duration;
    final int[] delays, starts;
    final Frame[] frames;
    private byte[] data;
    private Bitmap composition;
    private int composedFrame = -1;
    private final int profileOffset, profileLength;

    static final class Frame {
        final int x, y, width, height, delay, offset, length;
        final boolean dispose, noBlend, alphaChunk, alpha;
        Frame(int x, int y, int w, int h, int delay, int flags, int offset, int length,
                boolean alphaChunk, boolean alpha) {
            this.x=x; this.y=y; width=w; height=h; this.delay=delay;
            dispose=(flags & 1)!=0; noBlend=(flags & 2)!=0;
            this.offset=offset; this.length=length; this.alphaChunk=alphaChunk; this.alpha=alpha;
        }
    }
    private WebPAnimation(byte[] data, int w, int h, int background, int loops,
            ArrayList<Frame> list, int profileOffset, int profileLength) throws IOException {
        this.data=data; width=w; height=h; this.background=background; loopCount=loops;
        this.profileOffset=profileOffset; this.profileLength=profileLength;
        frames=list.toArray(new Frame[list.size()]);
        delays=new int[frames.length]; starts=new int[frames.length];
        long total=0;
        for(int i=0;i<frames.length;i++) {
            starts[i]=(int)total; delays[i]=frames[i].delay; total+=delays[i];
            if(total>Integer.MAX_VALUE) throw invalid("duration overflow");
        }
        duration=(int)total;
    }
    static boolean isWebP(byte[] data) {
        return data!=null && data.length>=12 && tag(data,0,"RIFF") && tag(data,8,"WEBP");
    }
    /** Header prefilter only; full parse still validates every animated container. */
    static boolean hasAnimationFlag(byte[] prefix) {
        return isWebP(prefix) && prefix.length >= 30 && tag(prefix,12,"VP8X") && (prefix[20]&2)!=0;
    }
    static { System.loadLibrary("rust_quickpic"); }

    static WebPAnimation parse(byte[] data) throws IOException {
        if (data == null) throw invalid("not a supported animation container");
        int[] layout = parseNative(data);
        if (layout == null) throw invalid("missing native animation metadata");
        ArrayList<Frame> frames = new ArrayList<Frame>((layout.length - 6) / 9);
        for (int p = 6; p < layout.length; p += 9) {
            int flags = layout[p + 8];
            frames.add(new Frame(layout[p], layout[p + 1], layout[p + 2], layout[p + 3],
                    layout[p + 4], layout[p + 5], layout[p + 6], layout[p + 7],
                    (flags & 1) != 0, (flags & 2) != 0));
        }
        return new WebPAnimation(data, layout[0], layout[1], layout[2], layout[3],
                frames, layout[4], layout[5]);
    }
    private static native int[] parseNative(byte[] data) throws IOException;
    private static boolean tag(byte[] data,int p,String text) {
        if(p<0 || data.length-p<4) return false;
        for(int i=0;i<4;i++) if((data[p+i]&255)!=text.charAt(i)) return false;
        return true;
    }
    private static IOException invalid(String text) {return new IOException("WebP "+text);}
    synchronized byte[] frameData(int index) throws IOException {
        if(data==null || index<0 || index>=frames.length) throw invalid("closed or invalid frame");
        Frame frame=frames[index];
        boolean extended=frame.alphaChunk || profileLength>0;
        int length=12+frame.length+(extended?18:0)+profileLength;
        if(length>MAX_BYTES) throw invalid("standalone frame too large");
        byte[] result=new byte[length];
        writeTag(result,0,"RIFF");write32(result,4,length-8);writeTag(result,8,"WEBP");
        int p=12;
        if(extended) {
            writeTag(result,p,"VP8X");write32(result,p+4,10);
            result[p+8]=(byte)((frame.alpha?0x10:0)|(profileLength>0?0x20:0));
            write24(result,p+12,frame.width-1);write24(result,p+15,frame.height-1);
            p+=18;
        }
        if(profileLength>0) {
            System.arraycopy(data,profileOffset,result,p,profileLength);p+=profileLength;
        }
        System.arraycopy(data,frame.offset,result,p,frame.length);
        return result;
    }
    private static void writeTag(byte[] data,int p,String text) {
        for(int i=0;i<4;i++) data[p+i]=(byte)text.charAt(i);
    }
    private static void write24(byte[] data,int p,int value) {
        data[p]=(byte)value;data[p+1]=(byte)(value>>>8);data[p+2]=(byte)(value>>>16);
    }
    private static void write32(byte[] data,int p,int value) {
        write24(data,p,value);data[p+3]=(byte)(value>>>24);
    }
    /** One dependency canvas per animation, independent of the UI's two output buffers.
     * Repeated requests reuse pixels. Backward requests (including a new loop's frame 0)
     * rebuild from ANIM background. Forward seeks composite every intervening frame.
     * The returned bitmap is owned here and is only copied while the handle lock is held.
     */
    synchronized Bitmap render(int target) throws IOException {
        if(data==null || target<0 || target>=frames.length) throw invalid("closed or invalid frame");
        if(composition==null) {
            composition=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
            new Canvas(composition).drawColor(background,PorterDuff.Mode.SRC);
            composedFrame=-1;
        } else if(target<composedFrame) {
            new Canvas(composition).drawColor(background,PorterDuff.Mode.SRC);
            composedFrame=-1;
        }
        Canvas canvas=new Canvas(composition);
        Paint replace=new Paint();replace.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC));
        for(int index=composedFrame+1;index<=target;index++) {
            if(index>0 && frames[index-1].dispose) {
                Frame previous=frames[index-1];replace.setColor(background);
                canvas.drawRect(previous.x,previous.y,previous.x+previous.width,
                        previous.y+previous.height,replace);
            }
            Frame frame=frames[index];byte[] encoded=frameData(index);
            Bitmap decoded=BitmapFactory.decodeByteArray(encoded,0,encoded.length);
            if(decoded==null) throw invalid("frame decode failed");
            try {
                if(decoded.getWidth()!=frame.width || decoded.getHeight()!=frame.height)
                    throw invalid("decoded frame dimensions mismatch");
                // SRC overwrites transparent pixels as required by noBlend; source-over
                // keeps dependency pixels under transparent pixels of a blended frame.
                canvas.drawBitmap(decoded,frame.x,frame.y,frame.noBlend?replace:null);
                composedFrame=index;
            } finally {decoded.recycle();}
        }
        return composition;
    }
    synchronized void close() {
        data=null;composedFrame=-1;
        if(composition!=null) {composition.recycle();composition=null;}
    }
}
