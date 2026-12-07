package com.alensw.ui.c;
/** Starts deletion of the selected files after user confirmation. */
class AlbumDeleteConfirmation implements java.lang.Runnable {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumDeleteConfirmation(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    @Override
    public void run() {
        this.controller.deleteSelection();
    }
}
