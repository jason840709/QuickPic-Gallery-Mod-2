package com.alensw.ui.c;

import io.github.jason840709.quickpic.QuickApp;
import java.util.HashSet;

/** Invalidate the displayed item after a move or copy callback. */
class ViewerMoveCopyCallback implements n {
    final PictureViewerController viewer;

    ViewerMoveCopyCallback(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void onTransferStarted(boolean copyOperation) {
        if (copyOperation) {
            return;
        }
        this.viewer.cancelDecodeRequests();
    }

    @Override
    public void onTransferCompleted(boolean copyOperation, HashSet completedRecords) {
        if (copyOperation || completedRecords.size() <= 0) {
            return;
        }
        QuickApp.u.invalidatePicture(this.viewer.currentUri, true);
        this.viewer.removeCurrentRecordAndNavigate();
    }
}
