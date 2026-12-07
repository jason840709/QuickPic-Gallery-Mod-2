package io.github.jason840709.quickpic;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import java.io.File;

/** Routes startup to moments, thumbnail grid or picture reader based on the input path. */
class ac implements Runnable {
    final boolean a;
    final Intent b;
    final boolean c;
    final File d;
    final io.github.jason840709.quickpic.GalleryActivity e;

    ac(io.github.jason840709.quickpic.GalleryActivity galleryActivity, boolean z, Intent intent, boolean z2, File file) {
        this.e = galleryActivity;
        this.a = z;
        this.b = intent;
        this.c = z2;
        this.d = file;
    }

    @Override
    public void run() {
        if (this.a) {
            this.e.a(com.alensw.ui.c.bz.class, this.b, (Bundle) null);
        }
        if (this.a || this.c) {
            this.e.a(com.alensw.ui.c.ThumbnailGridController.class, io.github.jason840709.quickpic.GalleryActivity.a((String) null, Uri.fromFile(this.d), this.b), (Bundle) null);
        }
        if (this.c) {
            return;
        }
        this.e.a(com.alensw.ui.c.PictureViewerController.class, io.github.jason840709.quickpic.GalleryActivity.a((String) null, Uri.fromFile(this.d), this.b), (Bundle) null);
    }
}
