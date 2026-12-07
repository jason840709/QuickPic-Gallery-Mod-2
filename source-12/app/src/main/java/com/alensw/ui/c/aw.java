package com.alensw.ui.c;

/** Notify the active folder periodically during a slideshow. */
class aw implements Runnable {
    final as a;

    aw(as viewer) {
        this.a = viewer;
    }

    @Override
    public void run() {
        if (this.a.H == 2) {
            this.a.C.getContentResolver().notifyChange(as.b(this.a).i(), null);
            this.a.b.postDelayed(this, 3600000L);
        }
    }
}
