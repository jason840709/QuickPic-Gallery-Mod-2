package com.alensw.ui.c;

import io.github.jason840709.quickpic.QuickApp;

/** Publishes a decoded thumbnail and schedules a redraw. */
class GridThumbnailCallback implements com.alensw.a.aj {
    final ThumbnailGridController controller;

    GridThumbnailCallback(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void onThumbnailDecoded(Object key, com.alensw.b.h.h decoded) {
        if (this.controller.H == 2) {
            QuickApp.w.a(key, (com.alensw.b.a.c) decoded.l());
            this.controller.imageGrid.h();
        }
    }
}
