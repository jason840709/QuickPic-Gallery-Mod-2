package com.alensw.ui.c;

import io.quickpic.eink.R;

/** Restores scroll position after the album contents are ready. */
class GridRestoreScrollRunnable implements Runnable {
    final Float savedPosition;
    final ThumbnailGridController controller;

    GridRestoreScrollRunnable(ThumbnailGridController grid, Float savedPosition) {
        this.controller = grid;
        this.savedPosition = savedPosition;
    }

    @Override
    public void run() {
        if (this.controller.H == 2) {
            if (this.controller.currentAlbum.j() == 0) {
                this.controller.imageGrid.setEmptyText(this.controller.g(R.string.no_picture_in_album));
            }
            if (this.savedPosition != null) {
                this.controller.imageGrid.setScrollPos(this.savedPosition.floatValue());
            }
            this.controller.imageGrid.requestLayout();
            this.controller.updateSelectionMode();
        }
    }
}
