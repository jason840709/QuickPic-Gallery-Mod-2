package com.alensw.b.a;

import java.util.LinkedHashMap;
import java.util.Map;

class i extends LinkedHashMap<Object,Object> {
    final h a;
    i(h owner, int initial, float loadFactor, boolean accessOrder) {
        super(initial, loadFactor, accessOrder);
        a = owner;
    }
    @Override protected boolean removeEldestEntry(Map.Entry<Object,Object> eldest) {
        if (size() <= h.a(a)) return false;
        if (eldest.getValue() != null) a.b(eldest.getValue());
        return true;
    }
}
