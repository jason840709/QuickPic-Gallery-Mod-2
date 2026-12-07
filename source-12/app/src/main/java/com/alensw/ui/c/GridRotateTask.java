package com.alensw.ui.c;

import android.app.Activity;

import com.alensw.a.d;
import com.alensw.ui.a.ao;

import io.github.jason840709.quickpic.QuickApp;
import java.util.HashSet;

/** Rotates the selected still images. */
class GridRotateTask extends ao {
    final HashSet<d> selection;
    final int rotationDegrees;
    final ThumbnailGridController controller;

    GridRotateTask(ThumbnailGridController grid, Activity activity, String title, int count, HashSet<d> images, int degrees) {
        super(activity, title, count);
        controller = grid;
        selection = images;
        rotationDegrees = degrees;
    }

    @Override
    protected void runInBackground() {
        for (d image : selection) {
            String path = image.a();
            if (image.c == 'I' && path.length() > 0) {
                int orientation = com.alensw.b.l.b.a(path, rotationDegrees, false);
                if (orientation != -1) {
                    QuickApp.w.c(image);
                    QuickApp.s.a(path, orientation);
                    QuickApp.r.invalidatePath(path);
                }
            }
            if (!d()) {
                return;
            }
        }
    }

    @Override
    protected void onTaskCompleted() {
        controller.imageGrid.requestLayout();
        QuickApp.o.a(controller.currentAlbum, true);
        controller.reloadAlbum();
    }
}
