package com.alensw.ui.c;

import android.app.Activity;

import com.alensw.a.ThumbnailDiskCache;
import com.alensw.a.d;
import com.alensw.ui.a.ao;

import io.github.jason840709.quickpic.QuickApp;
import java.io.File;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.HashSet;

/** Renames the selected media using the date placeholders shown in the dialog. */
class GridBatchRenameTask extends ao {
    final String renamePattern;
    final HashSet<d> selection;
    final ThumbnailDiskCache diskCache;
    final ArrayList<String> renamedFiles;
    final ThumbnailGridController controller;
    private final GregorianCalendar dateCalendar;
    private final int[] dateComponents;

    GridBatchRenameTask(ThumbnailGridController grid, Activity activity, String title, int count, String pattern, HashSet<d> selected,
       ThumbnailDiskCache thumbnails, ArrayList<String> renamed) {
        super(activity, title, count);
        controller = grid;
        renamePattern = pattern;
        selection = selected;
        diskCache = thumbnails;
        renamedFiles = renamed;
        dateCalendar = new GregorianCalendar();
        dateComponents = new int[ThumbnailGridController.RENAME_DATE_TOKENS.length];
    }

    private String formatTimestampName(long timestamp) {
        GregorianCalendar calendar = dateCalendar;
        int[] date = dateComponents;
        calendar.setTimeInMillis(timestamp);
        date[0] = calendar.get(Calendar.YEAR);
        date[1] = calendar.get(Calendar.MONTH) + 1;
        date[2] = calendar.get(Calendar.DAY_OF_MONTH);
        date[3] = calendar.get(Calendar.HOUR_OF_DAY);
        date[4] = calendar.get(Calendar.MINUTE);
        date[5] = calendar.get(Calendar.SECOND);
        String name = renamePattern;
        for (int tokenIndex = 0; tokenIndex < ThumbnailGridController.RENAME_DATE_TOKENS.length; tokenIndex++) {
            String value = Integer.toString(date[tokenIndex]);
            if (value.length() < 2) {
                value = "0" + value;
            }
            name = name.replace(ThumbnailGridController.RENAME_DATE_TOKENS[tokenIndex], value);
        }
        return name;
    }

    @Override
    protected void runInBackground() {
        for (d image : selection) {
            String oldName = image.b;
            String extension = com.alensw.b.l.b.a(oldName, false);
            File source = new File(controller.currentAlbum, oldName);
            String path = source.getPath();
            long timestamp = source.lastModified();
            com.alensw.b.h.c exif = com.alensw.b.h.c.a(path, true);
            if (exif != null) {
                timestamp = exif.a(timestamp);
                exif.a();
            }
            String newName = formatTimestampName(timestamp) + "." + extension;
            if (oldName.compareToIgnoreCase(newName) != 0) {
                File target = new File(controller.currentAlbum, newName);
                if (target.exists()) {
                    target = com.alensw.b.l.b.a(target, (String) null);
                }
                if (com.alensw.b.l.b.b(source, target.getName())) {
                    image.b = target.getName();
                    diskCache.invalidatePath(path);
                    renamedFiles.add(target.getName());
                }
            }
            if (!d()) {
                return;
            }
        }
    }

    @Override
    protected void onTaskCompleted() {
        QuickApp.s.a(controller.currentAlbum.getPath(), renamedFiles);
        QuickApp.o.a(controller.currentAlbum, true);
        if (controller.currentAlbum.g()) {
            controller.currentAlbum.l();
        }
        controller.selectedImages.clear();
        controller.reloadAlbum();
    }
}
