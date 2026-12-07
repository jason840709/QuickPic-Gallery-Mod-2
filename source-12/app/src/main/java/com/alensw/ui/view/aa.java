package com.alensw.ui.view;

import android.net.Uri;
import android.widget.ImageView;

class aa implements com.alensw.a.aj, Runnable {
    final com.alensw.ui.view.z a;
    private final ImageView b;
    private final Uri c;
    private com.alensw.b.h.h d;

    public aa(com.alensw.ui.view.z zVar, ImageView imageView, Uri uri) {
        this.a = zVar;
        this.b = imageView;
        this.c = uri;
    }

    @Override
    public void onThumbnailDecoded(Object obj, com.alensw.b.h.h hVar) {
        this.d = (com.alensw.b.h.h) hVar.l();
        io.github.jason840709.quickpic.QuickApp.w.a(obj, (com.alensw.b.a.c) hVar.l());
        this.b.post(this);
    }

    @Override
    public void run() {
        if (this.a.a(this.c) == this.b) {
            com.alensw.ui.view.z.a(this.b, this.d);
        }
        if (this.d != null) {
            this.d.m();
        }
        this.d = null;
    }
}
