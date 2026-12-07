package com.alensw.b.k;

/** Single consumer queue. The active request participates in deduplication. */
public class g {
    private long a;
    private c b;
    private e c;
    private final f d = new f();

    static e a(g owner, e active) { return owner.c = active; }
    static f a(g owner) { return owner.d; }
    static e b(g owner) { return owner.c; }

    protected e createRequest(int type, int first, int second, Object... arguments) {
        throw new RuntimeException("override!");
    }
    protected void initializeWorker() {}
    protected void cancelRequest(e active) {}
    protected int processRequest(e item) { return 0; }
    protected void d() {}

    public void a(boolean cancelActive) {
        synchronized (d) {
            d.a();
            if (cancelActive && c != null) cancelRequest(c);
        }
    }

    public void b() {
        if (b == null) b = new h(this);
        b.start();
        a = b.getId();
    }

    public boolean b(int type, int first, int second, Object... arguments) {
        synchronized (d) {
            if (c != null && c.a(type, first, second, arguments)) return false;
            if (d.a(type, first, second, arguments) != null) return false;
            d.a(createRequest(type, first, second, arguments));
            d.notifyAll();
            return true;
        }
    }

    public void c() {
        a(true);
        if (b != null) {
            b.a(d);
            b = null;
            a = 0;
        }
    }
}
