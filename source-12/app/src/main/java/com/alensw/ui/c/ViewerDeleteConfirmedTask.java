package com.alensw.ui.c;

/** Proceed with the confirmed file deletion. */
class ViewerDeleteConfirmedTask implements Runnable {
    final PictureViewerController viewer;

    ViewerDeleteConfirmedTask(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void run() {
        this.viewer.deleteCurrentPicture();
    }
}
