package com.alensw.b.i;

import android.util.Log;

/** Bounded reuse pool. Duplicate detection deliberately uses object identity. */
public class c<T> {
    private final Object[] entries;
    private int size;

    public c(int capacity) { entries = new Object[capacity]; }

    @SuppressWarnings("unchecked")
    public T a() {
        if (size == 0) return null;
        int index = --size;
        T value = (T) entries[index];
        entries[index] = null;
        return value;
    }

    protected void a(T discarded) { }

    public void b(T value) {
        for (int i = 0; i < size; i++) {
            if (entries[i] != value) continue;
            a(value);
            Log.e("Pool", "already in pool" + value);
            return;
        }
        if (size == entries.length) a(value);
        else entries[size++] = value;
    }
}
