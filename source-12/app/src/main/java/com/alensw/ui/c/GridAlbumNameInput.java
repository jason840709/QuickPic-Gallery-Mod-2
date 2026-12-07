package com.alensw.ui.c;

import com.alensw.ui.a.s;

/** Validates the requested album name before renaming. */
class GridAlbumNameInput implements s {
    final ThumbnailGridController controller;

    GridAlbumNameInput(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void onTextConfirmed(String requestedName) {
        String name = com.alensw.b.l.b.g(com.alensw.b.l.b.a(requestedName.trim(), '.'));
        if (name.length() == 0 || this.controller.currentAlbum.getName().equals(name)) {
            return;
        }
        this.controller.renameAlbum(name);
    }
}
