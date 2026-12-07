package io.github.jason840709.quickpic;

import android.preference.PreferenceManager;
import android.view.View;
import android.widget.AdapterView;

/** Routes a drawer item click to the selected gallery destination. */
class ai implements AdapterView.OnItemClickListener {
    final io.github.jason840709.quickpic.GalleryActivity a;

    ai(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        this.a = galleryActivity;
    }

    @Override
    public void onItemClick(AdapterView adapterView, View view, int i, long j) {
        io.github.jason840709.quickpic.GalleryActivity.b(this.a).d(3);
        com.alensw.bean.CommonRoot commonRootC = io.github.jason840709.quickpic.GalleryActivity.a(this.a).c(i);
        if (commonRootC == null) {
            return;
        }
        if (commonRootC.n != null) {
            boolean zB = com.alensw.ui.view.bc.b(commonRootC.n);
            io.github.jason840709.quickpic.aj ajVar = new io.github.jason840709.quickpic.aj(this, i, commonRootC);
            if (zB) {
                PreferenceManager.getDefaultSharedPreferences(this.a).edit().putString("last_drive", commonRootC.n).commit();
                ajVar.run();
            } else {
                com.alensw.ui.a.x.a(this.a, "protect_cloud", ajVar, null);
            }
        } else {
            io.github.jason840709.quickpic.GalleryActivity.a(this.a).a(adapterView, view, i, j);
        }
        String strA = com.alensw.ui.view.bc.a(commonRootC);
        if (strA != null) {
            com.alensw.b.f.a.a(this.a, com.alensw.b.f.b.b, strA);
        }
    }
}
