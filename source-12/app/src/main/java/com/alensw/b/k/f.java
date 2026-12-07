package com.alensw.b.k;

/** FIFO, accessed under the owner's queue monitor. */
public class f {
    private e a;
    private e b;

    public final e a(int type, int first, int second, Object... arguments) {
        for (e item = a; item != null; item = item.g) {
            if (item.a(type, first, second, arguments)) return item;
        }
        return null;
    }

    public void a() {
        for (e item = a; item != null; item = item.g) item.a();
        a = b = null;
    }

    public void a(e item) {
        if (a == null) a = item;
        else b.g = item;
        b = item;
        item.g = null;
    }

    public e b() {
        e head = a;
        if (head != null) {
            a = head.g;
            head.g = null;
            if (a == null) b = null;
        }
        return head;
    }
}
