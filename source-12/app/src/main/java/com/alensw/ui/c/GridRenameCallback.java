package com.alensw.ui.c;

/** Restores cursor and selection after a file rename. */
class GridRenameCallback implements o {
    final ThumbnailGridController controller;

    GridRenameCallback(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void onRenameCompleted(String oldName, String newName, int index) {
        this.controller.currentAlbum.quickpicCursor(index);
        if (this.controller.imageGrid.d) {
            this.controller.selectedImages.clear();
            com.alensw.a.d renamed = this.controller.currentAlbum.e(index);
            if (renamed != null) {
                this.controller.selectedImages.add(renamed);
            }
        }
        this.controller.imageGrid.requestLayout();
        this.controller.imageGrid.b(index);
    }
}
