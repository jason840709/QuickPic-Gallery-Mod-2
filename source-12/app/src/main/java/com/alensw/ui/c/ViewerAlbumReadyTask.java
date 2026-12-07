package com.alensw.ui.c;

import android.widget.Toast;
import io.quickpic.eink.R;
import java.io.File;

/** Resume the viewer once the album scan is ready. */
class ViewerAlbumReadyTask implements Runnable {
    final boolean startSlideshow;
    final PictureViewerController viewer;

    ViewerAlbumReadyTask(PictureViewerController viewer, boolean startSlideshow) {
        this.viewer = viewer;
        this.startSlideshow = startSlideshow;
    }

    @Override
    public void run() {
        if (this.viewer.album.j() == 0) {
            String path = this.viewer.currentUri.getPath();
            if (path == null) {
                Toast.makeText(this.viewer.C, R.string.no_picture_in_album, 1).show();
                this.viewer.E();
            }
            File file = new File(path);
            char mediaKind = com.alensw.b.f.c.a(path);
            com.alensw.a.e album = this.viewer.album;
            if (mediaKind == 0) {
                mediaKind = 'I';
            }
            album.a(mediaKind, (int) (file.lastModified() / 1000), file.length(), com.alensw.b.l.b.c(path));
        }
        if (this.viewer.H == 2) {
            if (this.startSlideshow) {
                this.viewer.toggleSlideshow();
            } else {
                this.viewer.synchronizeAlbumCursor();
            }
        }
    }
}
