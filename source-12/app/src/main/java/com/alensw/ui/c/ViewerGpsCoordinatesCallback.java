package com.alensw.ui.c;

import io.github.jason840709.quickpic.QuickApp;

/** Persist the coordinates discovered by the details flow. */
class ViewerGpsCoordinatesCallback implements GpsCoordinatesCallback {
    final com.alensw.a.d record;
    final PictureViewerController viewer;

    ViewerGpsCoordinatesCallback(PictureViewerController viewer, com.alensw.a.d record) {
        this.viewer = viewer;
        this.record = record;
    }

    @Override
    public void onDatesEdited(long latitudeMicrounits, long longitudeMicrounits) {
        if (this.record != null) {
            this.record.d = (int) (latitudeMicrounits / 1000);
            this.record.e = (int) (longitudeMicrounits / 1000);
        }
        if (this.viewer.album == null || !this.viewer.album.e()) {
            return;
        }
        this.viewer.album.l();
        QuickApp.o.a(this.viewer.album, this.viewer.album.quickpicCursor() < 4);
    }
}
