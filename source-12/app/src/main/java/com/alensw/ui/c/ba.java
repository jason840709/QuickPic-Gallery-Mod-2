package com.alensw.ui.c;

/** Dispatch the confirmed delete action to the viewer. */
class ba implements Runnable {
    final as a;

    ba(as viewer) {
        this.a = viewer;
    }

    @Override
    public void run() {
        this.a.m();
    }
}
