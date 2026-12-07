package com.alensw.jni;

import android.graphics.Bitmap;
import com.alensw.b.a.c;
import com.alensw.b.h.h;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.concurrent.ConcurrentHashMap;

/** Unordered Android payload store. Native state decides which retained frames to release. */
public final class RustThumbnailCache {
    static { System.loadLibrary("rust_quickpic"); }
    private static final class Item {
        final long id;
        final Object key;
        final Long idKey;
        c frame;
        Item(long id, Object key, c frame) { this.id = id; this.idKey=Long.valueOf(id); this.key = key; this.frame = frame; }
    }
    private final ConcurrentHashMap<Object,Item> keyed = new ConcurrentHashMap<>();
    private final HashMap<Long,Item> indexed = new HashMap<>();
    // Only payload publication, safe retains and bounded touch bookkeeping
    // take this lock. JNI and Bitmap release always happen outside it.
    private final Object lookup = new Object();
    private final LinkedHashMap<Long,Long> reads = new LinkedHashMap<>(16,.75f,true);
    private final long budget;
    private final boolean weighted;
    private long next;

    public static RustThumbnailCache create(int count, boolean covers) {
        return new RustThumbnailCache(count, Long.MAX_VALUE);
    }
    RustThumbnailCache(int count, long bytes) {
        weighted=bytes!=Long.MAX_VALUE;
        budget = openBudget(count, bytes);
        if (budget == 0) throw new OutOfMemoryError("Thumbnail budget allocation");
    }
    public int size() { return keyed.size(); }
    public boolean contains(Object key) { return key != null && keyed.containsKey(key); }
    public c get(Object key) { return read(key, false); }
    public c acquire(Object key) { return read(key, true); }

    private c read(Object key, boolean retain) {
        if (key == null) return null;
        Item item = keyed.get(key);
        if (item == null) return null;
        synchronized (lookup) {
            // The entry may have been replaced or retired since the map read.
            // Never increment a frame whose cache reference was already detached.
            if (item.frame == null) {
                item = keyed.get(key);
                if (item == null) return null;
            }
            reads.put(item.idKey,item.idKey);
            c frame = item.frame;
            if (retain) ((h)frame).l();
            return frame;
        }
    }
    public synchronized c put(Object key, c value) {
        h frame = (h)value;
        Bitmap bitmap = weighted?frame.d():null;
        Item item;
        c previous;
        synchronized (lookup) {
            item = keyed.get(key);
            previous = item == null ? null : item.frame;
            if (item == null) {
                item = new Item(++next, key, frame);
                keyed.put(key, item);
                indexed.put(item.id, item);
            } else item.frame = frame;
        }
        apply(1, item.id, bitmap == null ? 0 : bitmap.getAllocationByteCount());
        if (previous != null) ((h)previous).m();
        return previous;
    }
    public synchronized c remove(Object key) {
        Item item = key == null ? null : keyed.get(key);
        return item == null ? null : apply(2, item.id, 0);
    }
    public synchronized c evict() { return apply(3, 0, 0); }
    public synchronized void clear() { apply(4, 0, 0); }
    public synchronized void setLimit(int count) { apply(5, 0, count); }
    public synchronized void trim(int count) { apply(6, 0, count); }

    private c apply(int operation, long id, long argument) {
        c first=null;
        final c[] frames;
        synchronized(lookup) {
            int count=reads.size();long[] batch=new long[count];int index=0;
            for(long value:reads.values())batch[index++]=value;
            reads.clear();
            // Lookup/touch and eviction are one transaction, as in the
            // original access-order list monitor. Retains cannot race it.
            long[] retired=applyBudget(budget,batch,count,operation,id,argument);
            frames=new c[retired==null?0:retired.length];
            for(int i=0;i<frames.length;i++){
                Item item=indexed.remove(retired[i]);
                if(item==null)throw new IllegalStateException("Unknown thumbnail payload");
                keyed.remove(item.key);frames[i]=item.frame;item.frame=null;
            }
        }
        for(c frame:frames){if(first==null)first=frame;((h)frame).m();}
        return first;
    }
    private static native long openBudget(int limit, long bytes);
    private static native long[] applyBudget(long budget, long[] reads, int count, int operation, long id, long argument);
}
