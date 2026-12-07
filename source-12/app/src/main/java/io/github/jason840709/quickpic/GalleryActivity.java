package io.github.jason840709.quickpic;

import android.annotation.TargetApi;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.support.v4.widget.DrawerLayout;
import android.util.Log;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ListAdapter;
import android.widget.ListView;
import java.io.File;

/** Main launch Activity. Handles permission and incoming intent routing, then selects the album, grid or viewer controller. */
public class GalleryActivity extends com.alensw.ui.c.cx {
    private DrawerLayout e;
    private ViewGroup f;
    private ListView g;
    private android.support.a.a.a h;
    private com.alensw.ui.view.bc i;
    private int j;

    public static Intent a(String str, Uri uri, Intent intent) {
        Intent intent2 = new Intent(str, uri);
        if (intent != null) {
            intent2.putExtras(intent);
        }
        return intent2;
    }

    static com.alensw.ui.view.bc a(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        return galleryActivity.i;
    }

    static DrawerLayout b(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        return galleryActivity.e;
    }

    static android.support.a.a.a c(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        return galleryActivity.h;
    }

    private void c(ViewGroup viewGroup) {
        this.e = (DrawerLayout) viewGroup.findViewById(io.quickpic.eink.R.id.drawer_layout);
        this.f = (ViewGroup) this.e.findViewById(io.quickpic.eink.R.id.drawer_panel);
        this.g = (ListView) this.f.findViewById(io.quickpic.eink.R.id.drawer_list);
        this.h = new io.github.jason840709.quickpic.ag(this, this, this.e, Integer.valueOf(this.X), io.quickpic.eink.R.string.app_name, io.quickpic.eink.R.string.app_name);
        this.e.setDrawerListener(this.h);
        if (this.T == 0) {
            this.e.setScrimColor(g());
        }
        this.f.setOnClickListener(new io.github.jason840709.quickpic.ah(this));
        this.i = new com.alensw.ui.view.bc(this, this.g);
        this.g.setAdapter((ListAdapter) this.i);
        this.g.setClipToPadding(this.T != 0);
        if (this.T != 0) {
            this.g.setBackgroundColor(this.U);
        }
        this.g.setOnItemClickListener(new io.github.jason840709.quickpic.ai(this));
        this.g.setOnItemLongClickListener(new io.github.jason840709.quickpic.ak(this));
    }

    static ListView d(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        return galleryActivity.g;
    }

    static void e(io.github.jason840709.quickpic.GalleryActivity galleryActivity) {
        galleryActivity.e();
    }

    @TargetApi(19)
    private void onCreate__$appendSource(Bundle bundle) {
        String string;
        super.onCreate(bundle);
        Intent intent = getIntent();
        this.j = b(intent);
        if (bundle != null) {
            this.i.c = bundle.getInt("current_root");
        }
        if (d() > 0) {
            return;
        }
        Uri data = intent.getData();
        Uri uriFromFile = data;
        boolean z = data == null;
        SharedPreferences defaultSharedPreferences = PreferenceManager.getDefaultSharedPreferences(this);
        if (z && defaultSharedPreferences.getBoolean("open_last_folder", false) && (string = defaultSharedPreferences.getString("last_folder", null)) != null) {
            File file = new File(string);
            if (file.exists()) {
                uriFromFile = Uri.fromFile(file);
            }
        }
        io.github.jason840709.quickpic.ab abVar = new io.github.jason840709.quickpic.ab(this);
        if (this.j != 0) {
            a(com.alensw.ui.c.bz.class, intent, (Bundle) null);
            if (uriFromFile == null) {
                if (this.j == 1) {
                    uriFromFile = com.alensw.ui.activity.p.D;
                } else if (this.j == 2) {
                    uriFromFile = com.alensw.ui.activity.p.E;
                }
            }
            if (uriFromFile == null || !"file".equals(uriFromFile.getScheme())) {
                return;
            }
            a(com.alensw.ui.c.ThumbnailGridController.class, a(intent.getAction(), uriFromFile, intent), (Bundle) null);
            return;
        }
        if (uriFromFile == null) {
            if (intent.hasExtra("QuickPic.folder")) {
                com.alensw.bean.CommonFolder commonFolder = (com.alensw.bean.CommonFolder) intent.getParcelableExtra("QuickPic.folder");
                if (commonFolder != null) {
                    a(com.alensw.ui.c.AlbumListController.class, com.alensw.ui.c.AlbumListController.createFolderIntent(commonFolder, true, (String) null), (Bundle) null);
                    return;
                }
                return;
            }
            com.alensw.bean.CommonRoot commonRootA = this.i.a(defaultSharedPreferences.getString("last_drive", ""));
            if ("folders".equals(commonRootA.n)) {
                a(com.alensw.ui.c.bz.class, new Intent(), (Bundle) null);
            } else {
                a(com.alensw.ui.c.AlbumListController.class, com.alensw.ui.c.AlbumListController.createFolderIntent(commonRootA.k(), true, commonRootA.n), (Bundle) null);
            }
            if ("zh".equals(getResources().getConfiguration().locale.getLanguage())) {
            }
            return;
        }
        String strA = io.github.jason840709.quickpic.QuickApp.s.a(uriFromFile);
        if (strA != null) {
            File file2 = new File(strA);
            io.github.jason840709.quickpic.ac acVar = new io.github.jason840709.quickpic.ac(this, z, intent, file2.isDirectory(), file2);
            if (com.alensw.b.l.b.h(strA)) {
                com.alensw.ui.a.x.a(this, "protect_hidden", acVar, abVar);
                return;
            } else {
                acVar.run();
                return;
            }
        }
        if (!com.alensw.b.j.a.d(uriFromFile)) {
            a(com.alensw.ui.c.PictureViewerController.class, intent, (Bundle) null);
            return;
        }
        com.alensw.bean.CommonFile commonFileA = com.alensw.bean.UriFile.a(uriFromFile);
        if ((commonFileA instanceof com.alensw.bean.DocumentFile) && "vnd.android.document/directory".equals(commonFileA.b())) {
            io.github.jason840709.quickpic.ad adVar = new io.github.jason840709.quickpic.ad(this, com.alensw.ui.c.AlbumListController.createFolderIntent((com.alensw.bean.CommonFolder) new com.alensw.bean.DocumentFolder(commonFileA, uriFromFile.getAuthority(), ((com.alensw.bean.DocumentFile) commonFileA).k()), false, (String) null));
            if (com.alensw.b.j.a.c(uriFromFile)) {
                com.alensw.ui.a.x.a(this, "protect_cloud", adVar, abVar);
            } else {
                adVar.run();
            }
        }
    }

    @TargetApi(8)
    private void onCreate__$appendSource2(Bundle bundle) {
        onCreate__$appendSource(bundle);
        onCreate__$appendPatch(bundle);
        isStoragePermissionGranted();
    }

    @TargetApi(8)
    private void onCreate__$appendSource3(Bundle bundle) {
        onCreate__$appendSource2(bundle);
        onCreate__$appendPatch2(bundle);
    }

    private void onCreate__$appendSource4(Bundle bundle) {
        onCreate__$appendSource3(bundle);
    }

    private void onCreate__$appendSource5(Bundle var1) {
        onCreate__$appendSource4(var1);
        onCreate__$appendPatch4(var1);
    }

    @Override
    public void a(Rect rect) {
        super.a(rect);
        if (this.f != null) {
            ViewGroup.MarginLayoutParams viewGroup$MarginLayoutParams = (ViewGroup.MarginLayoutParams) this.f.getLayoutParams();
            viewGroup$MarginLayoutParams.topMargin = rect.top;
            viewGroup$MarginLayoutParams.bottomMargin = rect.bottom;
        }
    }

    @Override
    public void a(MenuItem menuItem, int i) {
        if (io.github.jason840709.quickpic.QuickApp.e) {
            i = 0;
        }
        super.a(menuItem, i);
    }

    @Override
    protected void a(com.alensw.ui.c.cu cuVar) {
        super.a(cuVar);
        g(true);
        h(true);
        if (this.j != 0 || this.h == null) {
            return;
        }
        boolean zB = this.h.b();
        boolean z = d() <= 1 && !(cuVar instanceof com.alensw.ui.c.PictureViewerController);
        this.h.a(z);
        if (z == zB || this.a != 3) {
            return;
        }
        new io.github.jason840709.quickpic.af(this, this.I, j(!z), z).a(Math.max(b(z ? false : true), 300L), true);
    }

    @Override
    public void a(boolean z) {
        if (this.j == 0) {
            this.e.a(z ? 0 : 1, 3);
        }
        super.a(z);
    }

    @Override
    protected ViewGroup a_() {
        ViewGroup viewGroup = (ViewGroup) View.inflate(this, io.quickpic.eink.R.layout.main, null);
        setContentView(viewGroup);
        c(viewGroup);
        return viewGroup;
    }

    public Handler b() {
        return this.A;
    }

    public boolean isStoragePermissionGranted() {
        return com.alensw.jni.PlatformCompat.hasStorage(this);
    }

    @Override
    public void onActivityResult(int i, int i2, Intent intent) {
        if (com.alensw.jni.PlatformCompat.onActivityResult(this, i, i2, intent)) {
            return;
        }
        super.onActivityResult(i, i2, intent);
    }

    @Override
    public void onBackPressed() {
        if (this.e.f(3)) {
            this.e.d(3);
        } else {
            super.onBackPressed();
        }
    }

    @Override
    public void onConfigurationChanged(Configuration configuration) {
        super.onConfigurationChanged(configuration);
        if (this.h != null) {
            this.h.a(configuration);
        }
    }
    /** Initialize the gallery window and route the startup request through the existing permission and Activity flow. */
    @Override
    public void onCreate(Bundle bundle) {
        if (!com.alensw.jni.PlatformCompat.hasStorage(this)) {
            super.onCreate(null);
            com.alensw.jni.PlatformCompat.showStorageGate(this);
        } else {
            onCreate__$appendSource5(bundle);
            onCreate__$appendPatch5(bundle);
            com.alensw.jni.PlatformCompat.onContentReady(this);
        }
    }
    /** Release the gallery-owned callbacks and resources before the Activity is discarded. */
    @Override
    public void onDestroy() {
        com.alensw.jni.PlatformCompat.onDestroyed(this);
        super.onDestroy();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem menuItem) {
        if (this.h.a(menuItem)) {
            return true;
        }
        if (this.e.e(3)) {
            this.e.d(3);
        }
        switch (menuItem.getItemId()) {
            case io.quickpic.eink.R.id.settings:
                com.alensw.ui.activity.a.a(this, new Intent(this, (Class<?>) com.alensw.ui.activity.MainPreference.class));
                return true;
            default:
                return super.onOptionsItemSelected(menuItem);
        }
    }

    @Override
    public void onPostCreate(Bundle bundle) {
        super.onPostCreate(bundle);
        if (this.j != 0) {
            this.h.a(false);
            this.e.a(1, 3);
            return;
        }
        this.h.a();
        this.h.a(d() <= 1 && !(c() instanceof com.alensw.ui.c.PictureViewerController));
        this.e.a(0, 3);
    }

    @Override
    public void onRequestPermissionsResult(int i, String[] strArr, int[] iArr) {
        super.onRequestPermissionsResult(i, strArr, iArr);
        com.alensw.jni.PlatformCompat.onRequestPermissionsResult(this, i);
    }

    @Override
    public void onResume() {
        super.onResume();
        com.alensw.jni.PlatformCompat.onResume(this);
    }

    @Override
    public void onSaveInstanceState(Bundle bundle) {
        super.onSaveInstanceState(bundle);
        if (this.i != null) {
            bundle.putInt("current_root", this.i.c);
        }
    }

    @Override
    public void onStop() {
        super.onStop();
        io.github.jason840709.quickpic.QuickApp.y = "";
    }

    private void onCreate__$appendPatch4(Bundle var1) {
        if (Build.VERSION.SDK_INT >= 30 && !Environment.isExternalStorageManager()) {
            Intent intent = new Intent("android.settings.MANAGE_APP_ALL_FILES_ACCESS_PERMISSION");
            intent.setData(Uri.parse("package:io.quickpic.eink"));
            startActivity(intent);
        }
    }

    @TargetApi(8)
    private void onCreate__$appendPatch(Bundle bundle) {
        Log.i("create data folder", "start fix");
        File directory = new File(getExternalFilesDir(null) + "");
        if (!directory.exists()) {
            directory.mkdirs();
        }
        Log.i("create data folder", "end fix");
    }

    @TargetApi(8)
    private void onCreate__$appendPatch2(Bundle bundle) {
        Log.i("fixsqlite", "startfix");
        File directory = new File(getExternalFilesDir(null) + "");
        if (!directory.exists()) {
            directory.mkdirs();
        }
        Log.i("fixsqlite", "endfix");
    }

    private void onCreate__$appendPatch5(Bundle bundle) {
    }
}
