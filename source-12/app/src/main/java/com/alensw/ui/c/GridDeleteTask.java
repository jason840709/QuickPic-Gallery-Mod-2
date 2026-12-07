package com.alensw.ui.c;

import android.app.Activity;
import android.app.Dialog;

import com.alensw.a.ba;
import com.alensw.a.ThumbnailDiskCache;
import com.alensw.a.d;
import com.alensw.jni.DeleteTiming;
import com.alensw.ui.a.ao;

import io.github.jason840709.quickpic.QuickApp;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;

/** Deletes the selected files and invalidates the corresponding media and thumbnail entries. */
class GridDeleteTask extends ao {
    final HashSet<d> selection;
    final ba mediaStore;
    final ThumbnailDiskCache diskCache;
    final ArrayList<d> removedFiles;
    final ThumbnailGridController controller;
    private DeleteTiming.Report quickpicDeleteTiming;

    GridDeleteTask(ThumbnailGridController grid, Activity activity, String title, int count, HashSet<d> selected,
       ba media, ThumbnailDiskCache thumbnails, ArrayList<d> removed) {
        super(activity, title, count);
        controller = grid;
        selection = selected;
        mediaStore = media;
        diskCache = thumbnails;
        removedFiles = removed;
    }

    @Override
    protected void runInBackground() {
        DeleteTiming.begin(this, selection.size());
        try {
            for (d image : selection) {
                DeleteTiming.beginFile();
                File file = new File(controller.currentAlbum, image.b);
                String path = file.getPath();
                int result = com.alensw.b.l.b.quickpicDelete(((Dialog) this).getContext(), file);
                boolean removed = result >= 0;
                if (removed) {
                    if (result == 0) {
                        mediaStore.quickpicTimedMetadata(path, image.c, false);
                    } else {
                        mediaStore.quickpicTimedForget(path);
                    }
                    diskCache.quickpicTimedForget(path);
                    removedFiles.add(image);
                }

                DeleteTiming.beginProgress();
                boolean proceed = d();
                DeleteTiming.endProgress();
                DeleteTiming.endFile(removed);
                if (!proceed) {
                    break;
                }
            }
        } finally {
            quickpicDeleteTiming = DeleteTiming.complete();
        }
    }

    @Override
    protected void onTaskCompleted() {
        if (removedFiles.isEmpty()) {
            controller.a(com.alensw.b.l.b.e(controller.currentAlbum.getPath()));
        } else {
            controller.removeImages(removedFiles);
            QuickApp.o.a(controller.currentAlbum, true);
        }
        controller.reloadAlbum();
        DeleteTiming.finish(this, quickpicDeleteTiming);
    }
}
