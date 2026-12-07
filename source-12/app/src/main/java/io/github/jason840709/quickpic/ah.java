package io.github.jason840709.quickpic;

import android.view.View;

/** Handles the gallery drawer action click. */
class ah implements View.OnClickListener {
    final io.github.jason840709.quickpic.GalleryActivity a;

    ah(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        this.a = galleryActivity;
    }

    @Override
    public void onClick(View view) {
        if (io.github.jason840709.quickpic.GalleryActivity.b(this.a).e(3)) {
            io.github.jason840709.quickpic.GalleryActivity.b(this.a).d(3);
        }
    }
}
