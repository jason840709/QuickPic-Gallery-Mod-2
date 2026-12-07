package com.alensw.ui.c;

import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.net.Uri;
import android.text.format.Formatter;

import com.alensw.a.d;
import com.alensw.jni.RustThumbnailQueue;
import com.alensw.ui.view.aj;
import com.alensw.ui.view.ak;

import io.github.jason840709.quickpic.CropActivity;
import io.github.jason840709.quickpic.QuickApp;
import java.io.File;

/** Adapter for the album grid and its directional viewport prefetch. */
class ThumbnailGridAdapter implements aj {
    final ThumbnailGridController controller;
    private int lastScrollDirection;

    ThumbnailGridAdapter(ThumbnailGridController grid) {
        controller = grid;
    }

    private void quickpicOriginalThumbnailViewport(int first, int end, int direction) {
        if (controller.H != 2) {
            return;
        }
        boolean forward = direction != 0 ? direction >= 0 : lastScrollDirection >= 0;
        if (lastScrollDirection != direction) {
            lastScrollDirection = direction;
            QuickApp.t.a(false);
        }
        int count = end - first;
        for (int offset = 0; offset < count; offset++) {
            int index = forward ? first + offset : end - 1 - offset;
            d image = controller.currentAlbum.e(index);
            if (image != null && !QuickApp.w.a(image)) {
                controller.requestThumbnail(image);
            }
        }
    }

    @Override
    public int getCount() {
        return controller.currentAlbum.j();
    }

    @Override
    public String getSectionLabel(int index) {
        d image = controller.currentAlbum.e(index);
        if (image == null) {
            return null;
        }
        if (controller.sortOrder == 5 || controller.sortOrder == 6) {
            return QuickApp.a(image.e * 1000L);
        }
        if (controller.sortOrder == 3 || controller.sortOrder == 1) {
            return QuickApp.a(image.d * 1000L);
        }
        if (controller.sortOrder == 7 || controller.sortOrder == 8) {
            return Formatter.formatFileSize(controller.C, image.f);
        }
        return controller.b(image.b);
    }

    @Override
    public void onViewportChanged(int first, int end, int direction) {
        quickpicOriginalThumbnailViewport(first, end, direction);
    }

    @Override
    public void setRangeSelected(int first, int end, boolean select) {
        for (int index = first; index < end; index++) {
            d image = controller.currentAlbum.e(index);
            if (image != null) {
                if (select) {
                    controller.selectedImages.add(image);
                } else {
                    controller.selectedImages.remove(image);
                }
            }
        }
        controller.imageGrid.b();
        controller.updateTitleAndCount();
    }

    @Override
    public void drawTileOverlay(int index, Canvas canvas, RectF bounds) {
        // This adapter leaves drawing to ImageGridView.
    }

    @Override
    public void bindTile(int index, ak tile) {
        d image = controller.currentAlbum.e(index);
        if (image == null) {
            return;
        }
        tile.a = QuickApp.w.quickpicAcquireThumbnail(image);
        boolean listMode = controller.browseMode == 2;
        if (image.c != 'I' || listMode) {
            tile.c = com.alensw.b.l.b.c(image.b);
        }
        if (listMode) {
            if (controller.sortOrder == 5 || controller.sortOrder == 6) {
                tile.d[1] = QuickApp.b(image.e * 1000L);
            } else if (controller.sortOrder == 3 || controller.sortOrder == 1) {
                tile.d[1] = QuickApp.b(image.d * 1000L);
            } else if (controller.sortOrder == 7 || controller.sortOrder == 8) {
                tile.d[1] = Formatter.formatFileSize(controller.C, image.f);
            }
        }
        if (controller.imageGrid.d && controller.selectedImages.contains(image)) {
            tile.b |= 2;
        }
    }

    @Override
    public void onItemClick(int index) {
        if (controller.H != 2) {
            return;
        }
        File file = controller.currentAlbum.c(index);
        char mediaType = controller.currentAlbum.f(index);
        if (controller.imageGrid.d) {
            d image = controller.currentAlbum.e(index);
            if (controller.selectedImages.contains(image)) {
                controller.selectedImages.remove(image);
            } else {
                controller.selectedImages.add(image);
            }
            controller.imageGrid.d(index);
            if (controller.C.q() && controller.selectedImages.isEmpty()) {
                controller.C.d(false);
            } else {
                controller.updateTitleAndCount();
            }
            return;
        }
        if (controller.pickMode == 0) {
            if (mediaType == 'I') {
                Uri uri = Uri.fromFile(file);
                String mime = controller.currentAlbum.g(index);
                controller.currentAlbum.quickpicCursor(index);
                controller.openImageViewer(uri, mime, false);
            } else if (mediaType == 'V') {
                com.alensw.ui.activity.a.a(controller.C, file.getPath());
            }
            return;
        }

        Intent request = controller.C.getIntent();
        controller.currentAlbum.quickpicCursor(index);
        if (mediaType == 'I' && request.hasExtra("crop")) {
            Intent crop = new Intent(request.getAction(), Uri.fromFile(file));
            crop.setClass(controller.C, CropActivity.class);
            crop.putExtras(request);
            com.alensw.ui.activity.a.a(controller.C, crop, 2);
        } else {
            controller.a(df.a(file.getPath(), mediaType), controller.currentAlbum.g(index));
        }
    }

    @Override
    public void onItemLongClick(int index) {
        if (controller.H == 2 && controller.pickMode == 0 && !controller.C.q()) {
            controller.C.d(true);
            setRangeSelected(index, index + 1, true);
        }
    }
}
