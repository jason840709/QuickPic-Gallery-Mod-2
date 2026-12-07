package com.alensw.ui.c;
/** Coalesces content changes into a delayed folder refresh on the controller's Handler. */
class AlbumContentObserver extends android.database.ContentObserver {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumContentObserver(com.alensw.ui.c.AlbumListController controller, android.os.Handler handler) {
        super(handler);
        this.controller = controller;
    }

    @Override
    public void onChange(boolean selfChange) {
        super.onChange(selfChange);
        this.controller.b.removeCallbacks(this.controller.refreshRunnable);
        this.controller.b.postDelayed(this.controller.refreshRunnable, com.alensw.b.j.a.c(this.controller.currentFolder.i()) ? 3000L : 300L);
    }
}
