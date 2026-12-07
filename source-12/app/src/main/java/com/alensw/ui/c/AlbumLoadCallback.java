package com.alensw.ui.c;
/** Merges completed folder results, restores scroll and the previous current item, and updates grid layout and loading state. */
class AlbumLoadCallback implements com.alensw.a.az {
    final com.alensw.ui.c.AlbumListController controller;
    private final com.alensw.bean.CommonFile previousCurrentFile;

    AlbumLoadCallback(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
        this.previousCurrentFile = this.controller.currentFolder != null ? this.controller.currentFolder.a(this.controller.currentFolder.quickpicCursor()) : null;
    }

    @Override
    public void onFolderLoadChanged(com.alensw.bean.CommonFolder folder, boolean changed) {
        if (!changed) {
            onFolderLoadCompleted(null, true);
        } else {
            this.controller.b.removeCallbacks(this.controller.refreshRunnable);
            this.controller.b.postDelayed(this.controller.refreshRunnable, 50L);
        }
    }

    @Override
    public void onFolderLoadCompleted(com.alensw.bean.CommonFolder folder, boolean finished) {
        this.controller.folderLoadFuture = ((com.alensw.b.k.d) null);
        if (this.controller.H == 0) {
            return;
        }
        if (folder != null) {
            this.controller.currentFolder.a(folder, true);
        }
        java.lang.Float savedPosition = (java.lang.Float) com.alensw.ui.c.AlbumListController.savedScrollPositions.remove(this.controller.currentFolder.i());
        if (savedPosition != null) {
            this.controller.imageGrid.setScrollPos(savedPosition.floatValue());
        }
        if (this.previousCurrentFile != null && !this.previousCurrentFile.equals(this.controller.currentFolder.a(this.controller.currentFolder.quickpicCursor()))) {
            this.controller.currentFolder.quickpicCursor(this.controller.currentFolder.a(this.previousCurrentFile));
        }
        if (this.controller.currentFolder.quickpicCursor() != -1) {
            this.controller.imageGrid.c(this.controller.currentFolder.quickpicCursor());
        }
        this.controller.imageGrid.requestLayout();
        this.controller.updateTitleAndCount();
        if (finished) {
            this.controller.c(false);
            if (this.controller.currentFolder.n()) {
                this.controller.imageGrid.setEmptyText(this.controller.g(io.quickpic.eink.R.string.no_picture_in_album));
            }
        }
    }
}
