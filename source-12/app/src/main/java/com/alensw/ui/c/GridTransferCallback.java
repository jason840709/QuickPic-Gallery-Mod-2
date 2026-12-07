package com.alensw.ui.c;

import java.util.HashSet;

/** Refreshes selection and album state after a move or copy. */
class GridTransferCallback implements n {
    final ThumbnailGridController controller;

    GridTransferCallback(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void onTransferStarted(boolean copy) {
        this.controller.releaseGridResources(false);
    }

    @Override
    public void onTransferCompleted(boolean copy, HashSet moved) {
        if (!copy) {
            this.controller.removeImages(moved);
            this.controller.updateSelectionMode();
        }
        this.controller.reloadAlbum();
    }
}
