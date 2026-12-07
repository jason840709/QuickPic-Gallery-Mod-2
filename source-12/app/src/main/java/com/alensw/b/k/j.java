package com.alensw.b.k;

import android.os.Process;

class j extends Thread {
    final i a;
    j(i factory, Runnable work) { super(work); a = factory; }
    @Override public void run() {
        Process.setThreadPriority(i.a(a));
        super.run();
    }
}
