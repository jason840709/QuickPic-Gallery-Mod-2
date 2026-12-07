package com.alensw.b.i;

import android.util.Log;

/** Fixed-size FIFO of ints. The legacy descriptor b is used by retained callers. */
public class b {
    private final int[] entries;
    private int count;
    private int head;
    private int tail;

    public b(int capacity) { entries = new int[capacity]; }

    public void a() { count = head = tail = 0; }

    public boolean a(int value) {
        int cursor = head;
        for (int remaining = count; remaining > 0; remaining--) {
            if (entries[cursor] == value) return true;
            if (++cursor == entries.length) cursor = 0;
        }
        return false;
    }

    public int b() {
        if (count == 0) {
            Log.e("IntQueue", "empty!");
            return 0;
        }
        int value = entries[head];
        entries[head] = 0;
        head = (head + 1) % entries.length;
        count--;
        return value;
    }

    public void b(int value) {
        if (count == entries.length) {
            Log.e("IntQueue", "full!");
            return;
        }
        entries[tail] = value;
        tail = (tail + 1) % entries.length;
        count++;
    }

    public final int c() { return count; }
}
