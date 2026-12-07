package com.alensw.ui.c;

import android.app.Activity;
import com.alensw.ui.a.ao;
import io.github.jason840709.quickpic.QuickApp;

/** Cleans up the thumbnail records belonging to the old album path. */
class GridAlbumRenameCleanupTask extends ao {
    final com.alensw.a.e oldAlbum;
    final ThumbnailGridController controller;

    GridAlbumRenameCleanupTask(ThumbnailGridController grid, Activity activity, String title, int count, com.alensw.a.e oldAlbum) {
        super(activity, title, count);
        this.controller = grid;
        this.oldAlbum = oldAlbum;
    }

    @Override
    protected void runInBackground() {
        QuickApp.r.invalidateDirectory(this.oldAlbum.getPath());
    }

    @Override
    protected void onTaskCompleted() {
        QuickApp.b(true);
        this.controller.reloadAlbum();
    }
}
