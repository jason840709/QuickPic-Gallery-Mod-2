package com.alensw.ui.view;

class ae implements Runnable {
    final com.alensw.ui.view.ImageGridView a;

    ae(com.alensw.ui.view.ImageGridView imageGridView) {
        this.a = imageGridView;
    }

    @Override
    public void run() {
        if (com.alensw.ui.view.ImageGridView.f(this.a) == null && !this.a.o.c()) {
            boolean z = com.alensw.ui.view.ImageGridView.h(this.a) >= 0;
            int i = com.alensw.ui.view.ImageGridView.i(this.a) - com.alensw.ui.view.ImageGridView.j(this.a);
            this.a.a(Math.max(z ? com.alensw.ui.view.ImageGridView.i(this.a) : com.alensw.ui.view.ImageGridView.j(this.a) - i, 0), Math.min(z ? com.alensw.ui.view.ImageGridView.i(this.a) + i : com.alensw.ui.view.ImageGridView.j(this.a), this.a.getCount()), false);
            return;
        }
        long jG = com.alensw.ui.view.ImageGridView.g(this.a) - System.currentTimeMillis();
        com.alensw.ui.view.ImageGridView imageGridView = this.a;
        if (jG <= 0) {
            jG = 300;
        }
        imageGridView.postDelayed(this, jG);
    }
}
