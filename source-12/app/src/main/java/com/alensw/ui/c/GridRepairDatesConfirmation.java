package com.alensw.ui.c;

/** Starts timestamp repair after confirmation. */
class GridRepairDatesConfirmation implements Runnable {
    final ThumbnailGridController controller;

    GridRepairDatesConfirmation(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void run() {
        this.controller.repairImageDates();
    }
}
