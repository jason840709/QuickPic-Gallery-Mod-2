package com.alensw.ui.c;

/** Starts selection deletion after confirmation. */
class GridDeleteConfirmation implements Runnable {
    final ThumbnailGridController controller;

    GridDeleteConfirmation(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void run() {
        this.controller.deleteSelection();
    }
}
