package com.alensw.ui.c;

/** Shared gallery content controller. Coordinates lifecycle, menus, dialogs and image operations for album, grid and reader pages. */
public class a extends com.alensw.ui.c.cu implements android.os.Handler.Callback {
    public static final boolean a;
    private static java.lang.String f;
    protected android.os.Handler b;
    protected android.view.ViewGroup c;
    protected android.view.View.OnClickListener d;
    protected com.alensw.ui.c.m e;

    static {
        a = android.os.Build.VERSION.SDK_INT < 14;
    }

    public static void a(android.content.Context context, com.alensw.b.h.j jVar, java.lang.String str) {
        if (jVar == null || jVar.d < 2) {
            return;
        }
        java.lang.String str2 = jVar.h;
        if (str2 == null) {
            str2 = "unknown";
        }
        java.lang.String str3 = str2.startsWith("video/") ? "video" : str2.endsWith("/gif") ? "gif" : "image";
        java.util.HashMap map = new java.util.HashMap(2);
        map.put("source", str);
        map.put("type", str3);
        com.alensw.b.f.a.a(context, com.alensw.b.f.b.e, map);
    }

    public static void a(android.content.Context context, java.lang.String str) {
        com.alensw.b.f.a.a(context, com.alensw.b.f.b.d, str);
    }

    static java.lang.String e(java.lang.String str) {
        f = str;
        return str;
    }

    @Override
    public long animateTransition(boolean z, android.graphics.RectF rectF) {
        if (!z && this.c != null && this.c.getVisibility() == 0) {
            this.c.setVisibility(4);
        }
        return super.animateTransition(z, rectF);
    }

    @Override
    @android.annotation.TargetApi(8)
    public void onResume() {
        super.onResume();
        java.lang.String strC = getAnalyticsScreenName();
        if (strC != null) {
            io.github.jason840709.quickpic.QuickApp.a(strC);
        }
        boolean z = (this instanceof com.alensw.ui.c.PictureViewerController) || (this instanceof com.alensw.ui.c.as);
        android.content.SharedPreferences defaultSharedPreferences = android.preference.PreferenceManager.getDefaultSharedPreferences(this.C);
        android.view.Window window = this.C.getWindow();
        int iA = com.alensw.b.l.b.a(defaultSharedPreferences.getString("screen_orientation", "-1"), -1);
        if (!z) {
            this.C.a(-1);
        } else if (iA != -2) {
            this.C.a(iA);
        }
        android.view.WindowManager.LayoutParams attributes = window.getAttributes();
        if (z && defaultSharedPreferences.getBoolean("auto_max_brightness", false)) {
            attributes.screenBrightness = 1.0f;
        } else {
            attributes.screenBrightness = -1.0f;
        }
        window.setAttributes(attributes);
        boolean z2 = defaultSharedPreferences.getBoolean("hide_status_bar", false);
        if (!this.C.e(defaultSharedPreferences.getBoolean("auto_hide_navigate_bar", false))) {
            z2 |= z;
        }
        window.setFlags(z2 ? 1024 : 0, 1024);
        this.C.a(this.c);
        if (z) {
            this.C.f(((int) this.C.b(true)) + 50);
        } else {
            this.C.a(z ? false : true);
        }
    }

    public void a(android.content.Intent intent) {
        intent.addFlags(1);
        com.alensw.ui.c.cx cxVar = this.C;
        com.alensw.jni.CompatIntents.prepareResult(cxVar, intent);
        cxVar.setResult(-1, intent);
        this.C.finish();
    }

    public void a(android.net.Uri uri) {
        com.alensw.ui.c.m mVar = this.e;
        this.e = null;
        if (mVar == null) {
            a(uri, "vnd.android.document/directory");
            return;
        }
        android.content.Intent intent = new android.content.Intent();
        intent.setDataAndType(uri, "vnd.android.document/directory");
        this.b.post(new com.alensw.ui.c.b(this, mVar, intent));
        E();
    }

    public void a(android.net.Uri uri, java.lang.String str) {
        android.content.Intent intent = new android.content.Intent();
        intent.setDataAndType(uri, str);
        a(intent);
    }

    @Override
    public void onCreate(android.os.Bundle bundle) {
        super.onCreate(bundle);
        this.b = new android.os.Handler(this);
        this.d = this.C.Z;
    }

    public final void a(android.view.Menu menu, int i, int i2) {
        this.C.a(menu.findItem(i), i2);
    }

    public final void a(android.view.Menu menu, int i, boolean z) {
        this.C.a(menu, i, z);
    }

    public final void a(android.view.MenuItem menuItem, int i) {
        this.C.a(menuItem, i);
    }

    public void a(com.alensw.a.e eVar) {
        a(eVar.getName(), android.net.Uri.fromFile(eVar), eVar.d(0));
    }

    public void a(com.alensw.a.e eVar, int i, com.alensw.ui.c.o oVar) {
        java.io.File fileC;
        if (eVar == null || (fileC = eVar.c(i)) == null) {
            return;
        }
        java.lang.String strC = com.alensw.b.l.b.c(fileC.getName());
        com.alensw.ui.a.f.a(this.C, io.quickpic.eink.R.string.rename, strC, (java.lang.CharSequence) null, new com.alensw.ui.c.g(this, strC, eVar, i, oVar));
    }

    public void a(com.alensw.a.e eVar, com.alensw.ui.a.s sVar) throws android.content.res.Resources.NotFoundException {
        java.util.ArrayList arrayList = new java.util.ArrayList();
        for (java.io.File parentFile = eVar; parentFile != null; parentFile = parentFile.getParentFile()) {
            java.lang.String path = parentFile.getPath();
            if (path.lastIndexOf(java.io.File.separatorChar) <= 0) {
                break;
            }
            arrayList.add(path);
        }
        if (arrayList.isEmpty()) {
            arrayList.add(eVar.getPath());
        }
        com.alensw.ui.a.f.a(this.C, io.quickpic.eink.R.string.exclude, io.quickpic.eink.R.string.exclude_confirm, arrayList, sVar);
    }

    public void a(com.alensw.a.e eVar, java.lang.Runnable runnable) {
        com.alensw.a.e eVar2 = new com.alensw.a.e(eVar.getPath(), eVar.e);
        eVar2.a(eVar, false);
        c(true);
        io.github.jason840709.quickpic.QuickApp.u.executeDecode(new com.alensw.ui.c.h(this, eVar2, eVar, runnable));
    }

    public void a(com.alensw.ui.c.m mVar) {
        this.e = mVar;
    }

    public void a(java.io.File file) {
        android.preference.PreferenceManager.getDefaultSharedPreferences(this.C).edit().putString("dest_folder", file.getPath()).commit();
        a(android.net.Uri.fromFile(file));
    }

    @android.annotation.TargetApi(11)
    public void a(java.lang.String str, android.net.Uri uri, android.net.Uri uri2) {
        java.lang.String strA = com.alensw.a.n.a(this.C).a(uri);
        com.alensw.b.h.h hVarA = strA != null ? io.github.jason840709.quickpic.QuickApp.r.acquireThumbnail(strA, 0L, new com.alensw.b.h.a()) : null;
        com.alensw.b.h.h hVarA2 = (hVarA == null || !hVarA.j()) ? io.github.jason840709.quickpic.QuickApp.r.acquireThumbnail(uri2, 0L, new com.alensw.b.h.a()) : hVarA;
        if (hVarA2 == null || !hVarA2.j()) {
            return;
        }
        android.content.res.Resources resourcesF = F();
        int launcherLargeIconSize = android.os.Build.VERSION.SDK_INT >= 11 ? ((android.app.ActivityManager) this.C.getSystemService("activity")).getLauncherLargeIconSize() : resourcesF.getDimensionPixelSize(17104896);
        android.graphics.Bitmap bitmapA = com.alensw.b.h.b.a(launcherLargeIconSize, launcherLargeIconSize, android.graphics.Bitmap.Config.ARGB_8888);
        if (bitmapA != null) {
            float f2 = resourcesF.getDisplayMetrics().density;
            int i = (int) (4.0f * f2);
            android.graphics.RectF rectF = new android.graphics.RectF(0.0f, 0.0f, launcherLargeIconSize, launcherLargeIconSize);
            android.graphics.Paint paint = new android.graphics.Paint(7);
            android.graphics.Matrix matrix = new android.graphics.Matrix();
            hVarA2.a(matrix, launcherLargeIconSize - (i * 2), launcherLargeIconSize - (i * 2), 2);
            matrix.postTranslate(i, i);
            paint.setColor(-1);
            paint.setShadowLayer(f2, f2, f2, -12303292);
            rectF.inset(2.0f, 2.0f);
            android.graphics.Canvas canvas = new android.graphics.Canvas(bitmapA);
            canvas.drawRect(rectF, paint);
            canvas.clipRect(i, i, launcherLargeIconSize - i, launcherLargeIconSize - i);
            paint.clearShadowLayer();
            canvas.drawBitmap(hVarA2.d(), matrix, paint);
            hVarA2.m();
            android.content.Intent intent = new android.content.Intent();
            intent.setComponent(new android.content.ComponentName(this.C.getPackageName(), io.github.jason840709.quickpic.GalleryActivity.class.getName()));
            intent.setData(uri);
            intent.addFlags(69730304);
            android.content.Intent intent2 = new android.content.Intent("com.android.launcher.action.INSTALL_SHORTCUT");
            intent2.putExtra("android.intent.extra.shortcut.NAME", str);
            intent2.putExtra("android.intent.extra.shortcut.INTENT", intent);
            intent2.putExtra("android.intent.extra.shortcut.ICON", bitmapA);
            intent2.putExtra("duplicate", false);
            this.C.sendBroadcast(intent2);
        }
    }

    public void a(java.util.HashSet hashSet, boolean z, com.alensw.ui.c.n nVar) {
        int size = hashSet.size();
        if (size == 0) {
            return;
        }
        if (this.C.q()) {
            this.C.d(false);
        }
        com.alensw.ui.c.c cVar = new com.alensw.ui.c.c(this, nVar, z, size, hashSet, this.C.getContentResolver());
        int i = z ? io.quickpic.eink.R.string.copy_to : io.quickpic.eink.R.string.move_to;
        android.content.Intent intent = new android.content.Intent("android.intent.action.PICK");
        intent.setType("vnd.android.document/directory");
        intent.putExtra("activity_title", g(i) + ":");
        ((com.alensw.ui.c.a) this.C.a(com.alensw.ui.c.bz.class, intent, (android.os.Bundle) null)).a(cVar);
    }

    public boolean a(int i) {
        android.content.SharedPreferences defaultSharedPreferences = android.preference.PreferenceManager.getDefaultSharedPreferences(this.C);
        io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumOptions();
        if (i == 1) {
            i = 1;
        } else if (i != 2) {
            i = (defaultSharedPreferences.getBoolean("include_video", true) ? 2 : 0) | 1;
        }
        boolean z = io.github.jason840709.quickpic.QuickApp.q.quickpicAlbumOptions() != i;
        if (z) {
            io.github.jason840709.quickpic.QuickApp.q.a(i, defaultSharedPreferences);
        }
        if (com.alensw.b.b.b.a(defaultSharedPreferences.getBoolean("sort_logical", true)) | z) {
            io.github.jason840709.quickpic.QuickApp.a(true);
        }
        return io.github.jason840709.quickpic.QuickApp.a(false);
    }

    public boolean a(com.alensw.a.e eVar, boolean z, java.lang.Runnable runnable) {
        java.lang.String path = eVar.getPath();
        if (!z) {
            if (!com.alensw.b.l.b.a((java.io.File) eVar, false) || eVar.a(true)) {
                a(eVar.getPath());
            } else {
                io.github.jason840709.quickpic.QuickApp.s.a();
                new com.alensw.ui.c.l(this, this.C, g(io.quickpic.eink.R.string.running_wait), 0, path).c();
            }
            return true;
        }
        if (eVar.g == 2) {
            android.widget.Toast.makeText(this.C, io.quickpic.eink.R.string.can_not_hide_camera_folder, 1).show();
            return false;
        }
        if (io.github.jason840709.quickpic.QuickApp.p.a(path)) {
            android.widget.Toast.makeText(this.C, "Can't hide the SD folder!", 1).show();
            return false;
        }
        new com.alensw.ui.c.j(this, this.C, g(io.quickpic.eink.R.string.running_wait), 0, eVar, io.github.jason840709.quickpic.QuickApp.s, path, runnable).c();
        return true;
    }

    public boolean a(java.lang.String str) {
        return this.C.a(str);
    }

    public java.lang.String b(java.lang.String str) {
        int iLastIndexOf = str.lastIndexOf(46);
        return iLastIndexOf < 0 ? str : iLastIndexOf <= 32 ? str.substring(0, iLastIndexOf) : str.substring(0, 32) + (char) 8230;
    }

    @Override
    public void onPause() {
        super.onPause();
        this.C.u();
        java.lang.String strC = getAnalyticsScreenName();
        if (strC != null) {
            io.github.jason840709.quickpic.QuickApp.b(strC);
        }
    }

    protected java.lang.String getAnalyticsScreenName() {
        return null;
    }

    public void c(java.lang.String str) throws android.content.res.Resources.NotFoundException {
        com.alensw.ui.a.f.a(this.C, 17039372, f, (java.lang.CharSequence) null, new com.alensw.ui.c.e(this, str));
    }

    public void d(java.lang.String str) {
        if (str == null) {
            return;
        }
        io.github.jason840709.quickpic.QuickApp.u.executeDecode(new com.alensw.ui.c.f(this, str));
    }

    public boolean d() {
        if (!io.github.jason840709.quickpic.QuickApp.s.c()) {
            return false;
        }
        com.alensw.ui.a.f.a((android.content.Context) this.C, 17039380, (java.lang.CharSequence) g(io.quickpic.eink.R.string.can_not_operate_now));
        return true;
    }

    public int[] e() {
        int i = (int) (F().getDisplayMetrics().density * (((io.github.jason840709.quickpic.QuickApp.h / 400) * 8) + 72));
        return new int[]{java.lang.Math.min(io.github.jason840709.quickpic.QuickApp.r.thumbnailWidth, i), java.lang.Math.min(io.github.jason840709.quickpic.QuickApp.r.thumbnailHeight, i)};
    }

    @Override
    public boolean handleMessage(android.os.Message message) {
        return false;
    }
}
