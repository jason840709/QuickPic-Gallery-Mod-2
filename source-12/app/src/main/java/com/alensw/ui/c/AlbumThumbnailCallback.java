package com.alensw.ui.c;
/** Retains a decoded thumbnail in the shared cache and requests a grid redraw only while the album controller is resumed. */
class AlbumThumbnailCallback implements com.alensw.a.aj {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumThumbnailCallback(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    @Override
    public void onThumbnailDecoded(java.lang.Object key, com.alensw.b.h.h decoded) {
        if (this.controller.H == 2) {
            io.github.jason840709.quickpic.QuickApp.w.a(key, (com.alensw.b.a.c) decoded.l());
            this.controller.imageGrid.h();
        }
    }
}
