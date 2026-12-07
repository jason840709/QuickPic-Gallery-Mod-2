package com.alensw.ui.c;
/** Releases grid resources before a transfer, removes successful moves from the source selection and reloads the folder when the transfer finishes. */
class AlbumTransferCallback implements com.alensw.ui.c.n {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumTransferCallback(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    @Override
    public void onTransferStarted(boolean copy) {
        this.controller.releaseGridResources(false);
    }

    @Override
    public void onTransferCompleted(boolean copy, java.util.HashSet movedFiles) {
        if (!copy) {
            this.controller.removeFiles(movedFiles);
            this.controller.updateSelectionMode();
        }
        this.controller.reloadFolder();
    }
}
