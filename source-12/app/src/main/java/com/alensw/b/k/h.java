package com.alensw.b.k;

class h extends c {
    final g a;
    h(g owner) { a = owner; }
    @Override public void run() {
        a.initializeWorker();
        f queue = g.a(a);
        int delay = 0;
        while (!a(delay)) {
            e item;
            synchronized (queue) {
                item = g.a(a, queue.b());
                if (item == null) {
                    // Recheck after taking the monitor: stop may have just notified.
                    if (!a(0)) try { queue.wait(); } catch (InterruptedException ignored) {}
                    continue;
                }
            }
            delay = a.processRequest(item);
            synchronized (queue) {
                item.a();
                g.a(a, null);
            }
        }
        a.d();
    }
}
