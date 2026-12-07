package com.alensw.ui.c;
/** Trims a confirmed folder name, removes boundary dots and submits nonempty names to the album controller. */
class AlbumNewFolderInput implements com.alensw.ui.a.s {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumNewFolderInput(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    @Override
    public void onTextConfirmed(java.lang.String requestedName) {
        java.lang.String folderName = com.alensw.b.l.b.a(requestedName.trim(), '.');
        if (folderName.length() == 0) {
            return;
        }
        this.controller.createChildFolder(folderName);
    }
}
