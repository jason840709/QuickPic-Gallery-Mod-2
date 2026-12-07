package com.alensw.ui.c;
/** Rotates eligible local images, updates media orientation and disk-cache entries, then refreshes the thumbnail model. */
class AlbumRotateTask extends com.alensw.ui.a.ao {
    final java.util.HashSet selection;
    final int degrees;
    final com.alensw.ui.c.AlbumListController controller;

    AlbumRotateTask(com.alensw.ui.c.AlbumListController controller, android.app.Activity activity, java.lang.String title, int count, java.util.HashSet selection, int degrees) {
        super(activity, title, count);
        this.controller = controller;
        this.selection = selection;
        this.degrees = degrees;
    }

    @Override
    protected void runInBackground() {
        int orientation;
        java.util.Iterator selectionIterator = this.selection.iterator();
        while (selectionIterator.hasNext()) {
            com.alensw.bean.CommonFile file = (com.alensw.bean.CommonFile) selectionIterator.next();
            java.lang.String path = file.j();
            if (path != null && file.h() == 'I' && (orientation = com.alensw.b.l.b.a(path, this.degrees, false)) != -1) {
                io.github.jason840709.quickpic.QuickApp.s.a(path, orientation);
                io.github.jason840709.quickpic.QuickApp.r.invalidatePath(path);
            }
            if (!d()) {
                return;
            }
        }
    }

    @Override
    protected void onTaskCompleted() {
        java.util.Iterator selectionIterator = this.selection.iterator();
        while (selectionIterator.hasNext()) {
            this.controller.thumbnailCache.c((com.alensw.bean.CommonFile) selectionIterator.next());
        }
        this.controller.imageGrid.requestLayout();
        this.controller.reloadFolder();
    }
}
