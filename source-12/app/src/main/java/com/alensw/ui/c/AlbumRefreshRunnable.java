package com.alensw.ui.c;
/** Invalidates the folder thumbnail and either defers refresh or reloads immediately according to viewer and controller lifecycle state. */
class AlbumRefreshRunnable implements java.lang.Runnable {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumRefreshRunnable(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    @Override
    public void run() {
        this.controller.invalidateFolderThumbnail();
        if (!this.controller.viewerOpen ? this.controller.H == 2 : this.controller.H != 0) {
            this.controller.refreshOnResume = true;
        } else {
            this.controller.releaseGridResources(false);
            this.controller.reloadFolder();
        }
    }
}
