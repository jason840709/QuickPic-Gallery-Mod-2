package com.alensw.ui.c;

import io.github.jason840709.quickpic.QuickApp;

/** Update the active URI and toolbar after rename. */
class ViewerRenameCallback implements o {
    final PictureViewerController viewer;

    ViewerRenameCallback(PictureViewerController viewer) {
        this.viewer = viewer;
    }

    @Override
    public void onRenameCompleted(String oldPath, String newPath, int renamedIndex) {
        QuickApp.u.invalidatePicture(this.viewer.currentUri, true);
        this.viewer.album.quickpicCursor(renamedIndex);
        this.viewer.currentUri = this.viewer.album.d(renamedIndex);
        this.viewer.pictureView.setPictureUri(this.viewer.currentUri);
        if (this.viewer.pictureActions != null) {
            this.viewer.pictureActions.a(this.viewer.currentUri);
        }
        this.viewer.b((CharSequence) com.alensw.b.l.b.c(newPath));
    }
}
