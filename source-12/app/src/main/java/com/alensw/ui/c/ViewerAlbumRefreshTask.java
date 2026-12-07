package com.alensw.ui.c;

/** Periodically reload the album while the viewer is active. */
class ViewerAlbumRefreshTask implements Runnable {
    final PictureViewerController viewer;

    ViewerAlbumRefreshTask(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void run() {
        if (this.viewer.H == 2) {
            if (this.viewer.album.m()) {
                this.viewer.a(this.viewer.album, (Runnable) null);
            }
            this.viewer.b.postDelayed(this, 60000L);
        }
    }
}
