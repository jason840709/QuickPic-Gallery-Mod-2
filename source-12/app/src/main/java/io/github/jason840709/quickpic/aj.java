package io.github.jason840709.quickpic;

import android.content.Intent;
import android.os.Bundle;

/** Applies the deferred default album or moments destination. */
class aj implements Runnable {
    final int a;
    final com.alensw.bean.CommonRoot b;
    final io.github.jason840709.quickpic.ai c;

    aj(io.github.jason840709.quickpic.ai aiVar, int i, com.alensw.bean.CommonRoot commonRoot) {
        this.c = aiVar;
        this.a = i;
        this.b = commonRoot;
    }

    @Override
    public void run() {
        io.github.jason840709.quickpic.GalleryActivity.e(this.c.a);
        if (io.github.jason840709.quickpic.GalleryActivity.a(this.c.a).c != this.a) {
            io.github.jason840709.quickpic.QuickApp.v.c();
            io.github.jason840709.quickpic.QuickApp.w.c();
        }
        if ("folders".equals(this.b.n)) {
            this.c.a.a(com.alensw.ui.c.bz.class, new Intent(), (Bundle) null);
        } else {
            this.c.a.a(com.alensw.ui.c.AlbumListController.class, com.alensw.ui.c.AlbumListController.createFolderIntent(this.b.k(), true, this.b.n), (Bundle) null);
        }
        io.github.jason840709.quickpic.GalleryActivity.a(this.c.a).a(this.a);
    }
}
