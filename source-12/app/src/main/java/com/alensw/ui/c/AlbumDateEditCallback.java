package com.alensw.ui.c;
/** Applies edited timestamps to the file and refreshes the folder model and grid layout when required. */
class AlbumDateEditCallback implements com.alensw.ui.c.GpsCoordinatesCallback {
    final com.alensw.bean.CommonFile file;
    final com.alensw.ui.c.AlbumListController controller;

    AlbumDateEditCallback(com.alensw.ui.c.AlbumListController controller, com.alensw.bean.CommonFile file) {
        this.controller = controller;
        this.file = file;
    }

    @Override
    public void onDatesEdited(long modified, long taken) {
        this.file.a(modified / 1000, taken / 1000);
        if (this.controller.currentFolder.m()) {
            this.controller.currentFolder.s();
            this.controller.imageGrid.requestLayout();
        }
    }
}
