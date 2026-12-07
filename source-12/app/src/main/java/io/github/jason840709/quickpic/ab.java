package io.github.jason840709.quickpic;

/** Finishes the GalleryActivity if no controller was attached after deferred startup. */
class ab implements Runnable {
    final io.github.jason840709.quickpic.GalleryActivity a;

    ab(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        this.a = galleryActivity;
    }

    @Override
    public void run() {
        if (this.a.d() == 0) {
            this.a.finish();
        }
    }
}
