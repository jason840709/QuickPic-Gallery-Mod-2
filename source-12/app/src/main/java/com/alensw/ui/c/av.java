package com.alensw.ui.c;

/** Run the next scheduled slideshow display on the viewer handler. */
class av implements Runnable {
    final as a;

    av(as viewer) {
        this.a = viewer;
    }

    @Override
    public void run() {
        as.n(this.a);
    }
}
