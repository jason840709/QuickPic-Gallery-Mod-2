package com.alensw.a;

class ax implements Runnable {
    final boolean a;
    final com.alensw.a.aw b;

    ax(com.alensw.a.aw awVar, boolean z) {
        this.b = awVar;
        this.a = z;
    }

    @Override
    public void run() {
        com.alensw.a.av.e(this.b.b).onFolderLoadChanged(com.alensw.a.av.c(this.b.b), this.a);
    }
}
