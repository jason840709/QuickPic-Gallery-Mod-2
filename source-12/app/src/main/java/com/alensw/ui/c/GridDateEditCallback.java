package com.alensw.ui.c;

import io.github.jason840709.quickpic.QuickApp;

/** Refreshes date labels and sort order after a date edit in details. */
class GridDateEditCallback implements GpsCoordinatesCallback {
    final com.alensw.a.d image;
    final ThumbnailGridController controller;

    GridDateEditCallback(ThumbnailGridController grid, com.alensw.a.d image) {
        this.controller = grid;
        this.image = image;
    }

    @Override
    public void onDatesEdited(long modified, long taken) {
        this.image.d = (int) (modified / 1000L);
        this.image.e = (int) (taken / 1000L);
        if (this.controller.currentAlbum.e()) {
            this.controller.currentAlbum.l();
            QuickApp.o.a(this.controller.currentAlbum, this.controller.currentAlbum.quickpicCursor() < 4);
            this.controller.imageGrid.requestLayout();
        }
    }
}
