package com.alensw.ui.c;
/** Deletes selected local or provider-backed entries, invalidates thumbnails for successes and reconciles selection after background work. */
class AlbumDeleteTask extends com.alensw.ui.a.ao {
    final java.util.HashSet selection;
    final android.content.ContentResolver resolver;
    final com.alensw.a.ThumbnailDiskCache diskCache;
    final java.util.ArrayList removedFiles;
    final com.alensw.ui.c.AlbumListController controller;
    private boolean quickpicSearchFailed;
    private com.alensw.jni.FolderDelete.Result quickpicSearchResult;

    AlbumDeleteTask(com.alensw.ui.c.AlbumListController controller, android.app.Activity activity, java.lang.String title, int count, java.util.HashSet selection, android.content.ContentResolver resolver, com.alensw.a.ThumbnailDiskCache diskCache, java.util.ArrayList removedFiles) {
        super(activity, title, count);
        this.controller = controller;
        this.selection = selection;
        this.resolver = resolver;
        this.diskCache = diskCache;
        this.removedFiles = removedFiles;
    }

    private boolean quickpicSearchFile(android.net.Uri uri) {
        if (!com.alensw.jni.SearchDelete.isFile(uri)) {
            return false;
        }
        java.lang.String path = uri.getPath();
        java.io.File file = new java.io.File(path);
        android.content.Context context = getContext();
        if (com.alensw.b.l.b.quickpicDelete(context, file) < 0 || !com.alensw.jni.SearchDelete.afterFile(context, uri)) {
            return false;
        }
        io.github.jason840709.quickpic.QuickApp.s.quickpicForget(path);
        return true;
    }

    @Override
    protected void runInBackground() {
        this.quickpicSearchResult = new com.alensw.jni.FolderDelete.Result(this.selection.size());
        for (Object item : this.selection) {
            com.alensw.bean.CommonFile file = (com.alensw.bean.CommonFile) item;
            android.net.Uri uri = file.i();
            boolean deleted;
            if (this.controller instanceof dc && com.alensw.jni.SearchDelete.alreadyGone(uri, this.quickpicSearchResult)) {
                deleted = true;
            } else if (this.controller instanceof dc && file instanceof com.alensw.bean.LocalFolder
                    && ((com.alensw.bean.LocalFolder) file).quickpicSearchDirectory != null) {
                String path = ((com.alensw.bean.LocalFolder) file).quickpicSearchDirectory;
                uri = android.net.Uri.fromFile(new java.io.File(path));
                deleted = com.alensw.jni.SearchDelete.deleteFolder(this, uri, this.quickpicSearchResult);
                if (!deleted && isShowing()) {
                    this.quickpicSearchFailed = true;
                }
            } else if (this.controller instanceof dc && file instanceof com.alensw.bean.LocalFile) {
                deleted = quickpicSearchFile(uri);
            } else {
                deleted = this.controller.isLocalFolder ? this.resolver.delete(uri, null, null) > 0 : com.alensw.b.j.a.b(this.resolver, uri);
            }
            if (deleted) {
                this.diskCache.invalidatePath(uri.toString());
                this.removedFiles.add(file);
            }
            if (!d()) break;
        }
        com.alensw.jni.FolderDelete.flush(this, this.quickpicSearchResult);
    }

    @Override
    protected void onTaskCompleted() {
        this.controller.removeFiles(this.removedFiles);
        this.controller.updateSelectionMode();
        this.controller.reloadFolder();
        com.alensw.jni.SearchDelete.finish(this, this.quickpicSearchFailed);
    }
}
