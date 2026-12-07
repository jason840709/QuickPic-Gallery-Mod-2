package com.alensw.ui.view;

class ab implements Runnable {
    final com.alensw.ui.view.ImageGridView a;

    ab(com.alensw.ui.view.ImageGridView imageGridView) {
        this.a = imageGridView;
    }

    @Override
    public void run() {
        this.a.b(-1, false);
    }
}
