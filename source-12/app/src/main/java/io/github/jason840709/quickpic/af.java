package io.github.jason840709.quickpic;

import android.view.View;
import android.view.animation.Interpolator;

/** Measures gallery drawer and gallery content in the shared container. */
class af extends com.alensw.ui.view.bt {
    final boolean a;
    final io.github.jason840709.quickpic.GalleryActivity b;

    af(io.github.jason840709.quickpic.GalleryActivity galleryActivity, View view, Interpolator interpolator, boolean z) {
        super(view, interpolator);
        this.b = galleryActivity;
        this.a = z;
    }

    @Override
    public void a() {
        io.github.jason840709.quickpic.GalleryActivity.c(this.b).a(this.a ? 1.0f : 0.0f);
    }

    @Override
    public void a(float f) {
        if (this.a) {
            f = 1.0f - f;
        }
        io.github.jason840709.quickpic.GalleryActivity.c(this.b).a(f);
    }
}
