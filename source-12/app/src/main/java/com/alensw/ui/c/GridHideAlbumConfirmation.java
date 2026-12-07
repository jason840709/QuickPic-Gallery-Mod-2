package com.alensw.ui.c;

import io.github.jason840709.quickpic.QuickApp;

/** Hides the album and refreshes the visible album list. */
class GridHideAlbumConfirmation implements Runnable {
    final ThumbnailGridController controller;

    GridHideAlbumConfirmation(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void run() {
        this.controller.a(this.controller.currentAlbum, true, (Runnable) null);
        if (QuickApp.q.quickpicAlbumHidden()) {
            return;
        }
        QuickApp.o.f(this.controller.currentAlbum);
        QuickApp.o.a(true);
    }
}
