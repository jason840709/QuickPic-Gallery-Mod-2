package com.alensw.ui.c;
/** Moves selected document URIs between folders, invalidates their thumbnails and removes successful moves from the displayed source list. */
class AlbumMoveTask extends com.alensw.ui.a.ao {
    final java.util.HashSet selection;
    final android.content.ContentResolver resolver;
    final android.net.Uri sourceFolderUri;
    final android.net.Uri targetFolderUri;
    final com.alensw.a.ThumbnailDiskCache diskCache;
    final java.util.ArrayList movedFiles;
    final com.alensw.ui.c.AlbumListController controller;

    AlbumMoveTask(com.alensw.ui.c.AlbumListController controller, android.app.Activity activity, java.lang.String title, int count, java.util.HashSet selection, android.content.ContentResolver resolver, android.net.Uri sourceFolderUri, android.net.Uri targetFolderUri, com.alensw.a.ThumbnailDiskCache diskCache, java.util.ArrayList movedFiles) {
        super(activity, title, count);
        this.controller = controller;
        this.selection = selection;
        this.resolver = resolver;
        this.sourceFolderUri = sourceFolderUri;
        this.targetFolderUri = targetFolderUri;
        this.diskCache = diskCache;
        this.movedFiles = movedFiles;
    }

    @Override
    protected void runInBackground() {
        java.util.Iterator selectionIterator = this.selection.iterator();
        while (selectionIterator.hasNext()) {
            com.alensw.bean.CommonFile file = (com.alensw.bean.CommonFile) selectionIterator.next();
            android.net.Uri fileUri = file.i();
            if (com.alensw.b.j.a.a(this.resolver, fileUri, this.sourceFolderUri, this.targetFolderUri)) {
                this.diskCache.invalidatePath(fileUri.toString());
                this.movedFiles.add(file);
            }
            if (!d()) {
                return;
            }
        }
    }

    @Override
    protected void onTaskCompleted() {
        this.controller.removeFiles(this.movedFiles);
        this.controller.updateSelectionMode();
        this.controller.reloadFolder();
    }
}
