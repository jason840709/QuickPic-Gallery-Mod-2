package com.alensw.ui.c;

import android.app.Activity;
import android.content.ContentValues;
import android.net.Uri;

import com.alensw.a.ba;
import com.alensw.a.d;
import com.alensw.ui.a.ao;

import io.github.jason840709.quickpic.QuickApp;
import java.io.File;
import java.util.ArrayList;

/** Synchronizes file and MediaStore timestamps in the album. */
class GridRepairDatesTask extends ao {
    final ArrayList<d> imagesToRepair;
    final ba mediaStore;
    final String[] dateColumnsToRepair;
    final ThumbnailGridController controller;

    GridRepairDatesTask(ThumbnailGridController grid, Activity activity, String title, int count, ArrayList<d> images,
       ba media, String[] dateColumns) {
        super(activity, title, count);
        controller = grid;
        imagesToRepair = images;
        mediaStore = media;
        dateColumnsToRepair = dateColumns;
    }

    @Override
    protected void runInBackground() {
        for (d image : imagesToRepair) {
            File file = new File(controller.currentAlbum, image.b);
            String path = file.getPath();
            long modified = file.lastModified();
            long taken = com.alensw.b.l.b.a(file, image.c, modified);
            Integer mediaId = mediaStore.a(path, image.c);
            Uri collection = null;
            String where = null;
            if (mediaId != null) {
                collection = ba.a(image.c);
                where = "_id=" + mediaId;
                if (image.c == 'V' && taken == modified) {
                    Long storedTaken = mediaStore.a(collection, dateColumnsToRepair, where);
                    if (storedTaken != null && storedTaken > 0L) {
                        taken = storedTaken;
                    }
                }
            }
            if (modified != taken) {
                try {
                    if (file.setLastModified(taken)) {
                        modified = taken;
                    }
                } catch (Throwable ignored) {
                    // Keep the file's original timestamp if the filesystem cannot set it.
                }
            }
            image.d = (int) (modified / 1000L);
            image.e = (int) (taken / 1000L);
            QuickApp.r.updateModifiedTime(path, (int) (modified / 1000L));
            if (where != null) {
                ContentValues values = new ContentValues();
                values.put("datetaken", taken);
                values.put("date_modified", (int) (modified / 1000L));
                mediaStore.a(collection, values, where, null);
            }
            if (!d()) {
                return;
            }
        }
    }

    @Override
    protected void onTaskCompleted() {
        if (controller.currentAlbum.e()) {
            controller.currentAlbum.l();
            controller.imageGrid.requestLayout();
        }
    }
}
