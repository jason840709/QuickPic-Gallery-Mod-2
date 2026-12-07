package com.alensw.b.a;

import java.lang.reflect.Method;
import java.util.LinkedHashMap;

/** Small access-ordered lookup with a release hook for replaced and evicted values. */
public class h {
    private final int a;
    private final LinkedHashMap<Object,Object> b;
    private static Method c;
    static {
        try { c = LinkedHashMap.class.getMethod("eldest"); }
        catch (Throwable unavailable) {}
    }

    public h(int capacity) {
        a = capacity;
        b = new i(this, capacity > 0 ? capacity : 256, 0.75f, true);
    }
    static int a(h owner) { return owner.a; }
    public final Object a(Object key) { return b.get(key); }
    public Object a(Object key, Object value) {
        Object previous = b.put(key, value);
        if (previous != null && previous != value) b(previous);
        return previous;
    }
    protected void b(Object retired) {}
}
