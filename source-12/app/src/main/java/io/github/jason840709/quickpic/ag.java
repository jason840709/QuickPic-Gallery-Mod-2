package io.github.jason840709.quickpic;

import android.app.Activity;
import android.support.v4.widget.DrawerLayout;
import android.view.View;

/** Drawer lifecycle callback. Restores title and focus for the active drawer or page. */
class ag extends android.support.a.a.a {
    final io.github.jason840709.quickpic.GalleryActivity a;

    ag(io.github.jason840709.quickpic.GalleryActivity galleryActivity, Activity activity, DrawerLayout drawerLayout, Object obj, int i, int i2) {
        super(activity, drawerLayout, obj, i, i2);
        this.a = galleryActivity;
    }

    @Override
    public void a(View view) {
        super.a(view);
        this.a.setTitle(io.quickpic.eink.R.string.app_name);
        this.a.a((CharSequence) null);
        io.github.jason840709.quickpic.GalleryActivity.d(this.a).requestFocus();
        com.alensw.b.f.a.a(this.a, com.alensw.b.f.b.a);
    }

    @Override
    public void a(View view, boolean z, int i) {
        if (!z || i == 0) {
            return;
        }
        io.github.jason840709.quickpic.GalleryActivity.a(this.a).a();
    }

    @Override
    public void b(View view) {
        super.b(view);
        com.alensw.ui.c.cu cuVarC = this.a.c();
        if (cuVarC != null) {
            this.a.setTitle(cuVarC.B());
            this.a.a(cuVarC.C());
            cuVarC.D().requestFocus();
        }
    }
}
