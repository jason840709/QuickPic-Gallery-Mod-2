package com.alensw.ui.activity;

final class l implements Runnable {
    final com.alensw.ui.b.a a;

    l(com.alensw.ui.b.a aVar) {
        this.a = aVar;
    }

    @Override
    public void run() {
        this.a.a();
    }
}
