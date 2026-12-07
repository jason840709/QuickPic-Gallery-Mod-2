package io.github.jason840709.quickpic;

import android.view.View;
import android.widget.AdapterView;

/** Handles a gallery drawer item long press. */
class ak implements AdapterView.OnItemLongClickListener {
    final io.github.jason840709.quickpic.GalleryActivity a;

    ak(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        this.a = galleryActivity;
    }

    @Override
    public boolean onItemLongClick(AdapterView adapterView, View view, int i, long j) {
        return io.github.jason840709.quickpic.GalleryActivity.a(this.a).b(adapterView, view, i, j);
    }
}
