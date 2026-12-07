package io.github.jason840709.quickpic;

import android.content.Intent;
import android.os.Bundle;

/** Opens the album controller with the prepared intent. */
class ad implements Runnable {
    final Intent a;
    final io.github.jason840709.quickpic.GalleryActivity b;

    ad(io.github.jason840709.quickpic.GalleryActivity galleryActivity, Intent intent) {
        this.b = galleryActivity;
        this.a = intent;
    }

    @Override
    public void run() {
        this.b.a(com.alensw.ui.c.AlbumListController.class, this.a, (Bundle) null);
    }
}
