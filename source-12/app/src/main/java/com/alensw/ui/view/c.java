package com.alensw.ui.view;

class c implements Runnable {
    final com.alensw.ui.view.a a;

    c(com.alensw.ui.view.a aVar) {
        this.a = aVar;
    }

    @Override
    public void run() {
        this.a.a(com.alensw.ui.view.a.a(this.a) ? 3 : 0);
    }
}
