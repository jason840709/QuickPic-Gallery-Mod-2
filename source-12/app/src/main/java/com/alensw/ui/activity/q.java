package com.alensw.ui.activity;

class q implements Runnable {
    final p a;

    q(p pVar) {
        this.a = pVar;
    }

    @Override
    public void run() {
        this.a.recreate();
    }
}
