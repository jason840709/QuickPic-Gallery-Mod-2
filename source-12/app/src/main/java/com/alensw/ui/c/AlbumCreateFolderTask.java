package com.alensw.ui.c;
/** Creates a child directory through the existing document-provider bridge, then reloads a resumed album controller after success. */
class AlbumCreateFolderTask extends com.alensw.ui.a.ao {
    final android.content.ContentResolver resolver;
    final android.net.Uri parentUri;
    final java.lang.String folderName;
    final com.alensw.ui.c.AlbumListController controller;
    private boolean created;

    AlbumCreateFolderTask(com.alensw.ui.c.AlbumListController controller, android.app.Activity activity, java.lang.String title, int count, android.content.ContentResolver resolver, android.net.Uri parentUri, java.lang.String folderName) {
        super(activity, title, count);
        this.controller = controller;
        this.resolver = resolver;
        this.parentUri = parentUri;
        this.folderName = folderName;
    }

    @Override
    protected void runInBackground() {
        this.created = com.alensw.b.j.a.a(this.resolver, this.parentUri, "vnd.android.document/directory", this.folderName) != null;
    }

    @Override
    protected void onTaskCompleted() {
        if (this.created && this.controller.H == 2) {
            this.controller.releaseGridResources(false);
            this.controller.reloadFolder();
        }
    }
}
