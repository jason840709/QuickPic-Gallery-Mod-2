package io.github.jason840709.quickpic;

import android.content.SharedPreferences;
import com.alensw.jni.RustMaintenanceRules;

import static com.alensw.jni.RustMaintenanceRules.*;

/** Application-wide startup and lifecycle. Owns storage, scan and worker services; applies one Rust preference plan through SharedPreferences. */
public class QuickApp extends android.app.Application {
    private static io.github.jason840709.quickpic.QuickApp B;
    public static boolean b;
    public static boolean c;
    public static boolean d;
    public static boolean e;
    public static int f;
    public static int g;
    public static int h;
    public static int i;
    public static int j;
    public static int k;
    public static String l;
    public static java.text.DateFormat m;
    public static java.text.DateFormat n;
    public static com.alensw.a.x o;
    public static com.alensw.a.bh p;
    public static com.alensw.a.s q;
    public static com.alensw.a.ThumbnailDiskCache r;
    public static com.alensw.a.ba s;
    public static com.alensw.a.ah t;
    public static com.alensw.a.PictureLoader u;
    public static com.alensw.b.a.a v;
    public static com.alensw.b.a.a w;
    public static boolean x;
    public static String y;
    private final java.util.concurrent.atomic.AtomicInteger startedActivities = new java.util.concurrent.atomic.AtomicInteger();
    private final java.util.concurrent.atomic.AtomicInteger resumedActivities = new java.util.concurrent.atomic.AtomicInteger();
    private final java.util.ArrayList deferredActivityCallbacks = new java.util.ArrayList();
    public static final int[] a = {2560, 2048, 1920, 1800, 1600, 1280, 1024, 960, 800, 480, 320};
    private static java.util.concurrent.atomic.AtomicBoolean z = new java.util.concurrent.atomic.AtomicBoolean();
    private static java.util.concurrent.atomic.AtomicBoolean A = new java.util.concurrent.atomic.AtomicBoolean();
    private static final String[] F = {null, "com.samsung.app.playreadyui", "com.htc", "com.meizu.mstore"};
    private static final byte[] G = {-45, 109, -115, -86, 103, -104, -36, 66, -81, -48, 74, 14, 59, 19, 77, 77};
    private static final byte[] H = {-62, 127, -75, -92, 71, 60, 75, 55, 95, -99, -31, 66, 64, 111, 101, 101};

    public static io.github.jason840709.quickpic.QuickApp a() {
        return B;
    }

    public static String a(long j2) {
        return m.format(Long.valueOf(j2));
    }

    static java.util.concurrent.atomic.AtomicInteger a(io.github.jason840709.quickpic.QuickApp quickApp) {
        return quickApp.startedActivities;
    }

    public static void a(android.content.Context context) {
        a(context, new android.content.Intent("android.intent.action.MEDIA_MOUNTED", android.net.Uri.fromFile(android.os.Environment.getExternalStorageDirectory())));
    }

    public static void a(android.content.Context context, android.content.Intent intent) {
        try {
            context.getApplicationContext().sendBroadcast(intent);
        } catch (Throwable th) {
        }
    }

    public static void a(String str) {
        try {
            com.alensw.b.f.a.a(str);
        } catch (Throwable th) {
        }
    }

    public static boolean a(boolean z2) {
        if (z2) {
            x = false;
        }
        return A.getAndSet(z2);
    }

    public static void applyHiddenAfterUnlock() {
        if (android.preference.PreferenceManager.getDefaultSharedPreferences(B).getBoolean("startup_show_hidden", true)) {
            applyHiddenDefault();
        }
    }

    public static void applyHiddenDefault() {
        com.alensw.a.s sVar = q;
        if (sVar != null) {
            android.content.SharedPreferences defaultSharedPreferences = android.preference.PreferenceManager.getDefaultSharedPreferences(B);
            boolean z2 = defaultSharedPreferences.getBoolean("startup_show_hidden", true);
            if (z2 && defaultSharedPreferences.getBoolean("protect_hidden", z2)) {
                String string = defaultSharedPreferences.getString("password", "");
                if (string.length() != 0 && !string.equals(y)) {
                    z2 = false;
                }
            }
            if (sVar.quickpicAlbumHidden() != z2) {
                sVar.quickpicAlbumHidden(z2);
                o.a(false);
            }
        }
    }

    public static String b(long j2) {
        return m.format(Long.valueOf(j2)) + ' ' + n.format(Long.valueOf(j2));
    }

    static java.util.concurrent.atomic.AtomicInteger b(io.github.jason840709.quickpic.QuickApp quickApp) {
        return quickApp.resumedActivities;
    }

    public static void b(String str) {
        try {
            com.alensw.b.f.a.b(str);
        } catch (Throwable th) {
        }
    }

    public static boolean b(boolean z2) {
        if (z2) {
            x = false;
        }
        return z.getAndSet(z2);
    }

    private int f() {
        for (int i2 = 1; i2 < F.length; i2++) {
            if (com.alensw.b.l.b.a(this, F[i2])) {
                return i2;
            }
        }
        return 0;
    }

    @android.annotation.TargetApi(14)
    private boolean g() {
        boolean z2 = false;
        android.content.res.Resources resources = getResources();
        android.content.res.Configuration configuration = resources.getConfiguration();
        android.util.DisplayMetrics displayMetrics = resources.getDisplayMetrics();
        com.alensw.b.h.b.a(this);
        b = (configuration.screenLayout & 15) >= 3;
        e = getPackageManager().hasSystemFeature("android.hardware.type.television");
        h = (int) (Math.min(displayMetrics.widthPixels, displayMetrics.heightPixels) / displayMetrics.density);
        if (android.os.Build.VERSION.SDK_INT >= 13 && h < configuration.smallestScreenWidthDp) {
            h = configuration.smallestScreenWidthDp;
        }
        g = Math.round(h * displayMetrics.density);
        int iMax = Math.max(displayMetrics.widthPixels, displayMetrics.heightPixels);
        int[] iArr = a;
        int length = iArr.length;
        int i2 = 0;
        int i3 = iMax;
        while (true) {
            if (i2 < length) {
                int i4 = iArr[i2];
                if (iMax == i4) {
                    break;
                }
                if (iMax > i4) {
                    iMax = i3;
                    break;
                }
                i2++;
                i3 = i4;
            } else {
                break;
            }
        }
        f = iMax;
        if (android.os.Build.VERSION.SDK_INT >= 14 && !android.view.ViewConfiguration.get(this).hasPermanentMenuKey()) {
            z2 = true;
        }
        d = z2;
        c = com.alensw.b.l.b.a(this, "com.google.android.gms");
        i = Math.max(resources.getInteger(17694721), 400);
        l = j == 2 ? "100MEDIA" : "Camera";
        m = java.text.DateFormat.getDateInstance();
        n = android.text.format.DateFormat.getTimeFormat(this);
        o = new com.alensw.a.x();
        p = new com.alensw.a.bh(this);
        q = new com.alensw.a.s(this);
        applyHiddenDefault();
        com.alensw.jni.ScreensaverOptions.initialize(this);
        r = new com.alensw.a.ThumbnailDiskCache(this);
        t = new com.alensw.a.ah(this);
        u = new com.alensw.a.PictureLoader(this);
        s = new com.alensw.a.ba(this);
        com.alensw.a.c.a(this, p);
        com.alensw.b.h.n.a(this, g);
        // Warm the MediaStore bucket index off the launch thread using the picture scheduler.
        u.executeDecode(new io.github.jason840709.quickpic.bb(this, getContentResolver()));
        int i5 = r.memoryThumbnailLimit;
        int i6 = i5 / 2;
        io.github.jason840709.quickpic.bc bcVar = new io.github.jason840709.quickpic.bc(this, i6);
        bcVar.quickpicThumbnailBudget(i6, true);
        v = bcVar;
        io.github.jason840709.quickpic.bd bdVar = new io.github.jason840709.quickpic.bd(this, i5);
        bdVar.quickpicThumbnailBudget(i5, false);
        w = bdVar;
        return true;
    }

    /** Apply defaults and old-key migration once, preserving explicit stored values and key types. */
    @android.annotation.TargetApi(9)
    private void initializePreferences() {
        SharedPreferences prefs = android.preference.PreferenceManager.getDefaultSharedPreferences(this);
        com.alensw.a.c.a = prefs.getString("external_sd_uuid", null);
        String oldTheme = prefs.getString("bkgnd_theme", null);
        int kind = oldTheme == null ? NO_THEME : "4".equals(oldTheme) ? LEGACY_BLACK_THEME : LEGACY_NUMERIC_THEME;
        boolean hasControls = prefs.contains("show_controls");
        int stored = (prefs.contains("split_bar") ? HAS_SPLIT_BAR : 0)
                | (prefs.contains("auto_hide_navigate_bar") ? HAS_AUTO_HIDE : 0)
                | (hasControls ? HAS_CONTROLS : 0)
                | (!hasControls && prefs.getBoolean("show_details", false) ? LEGACY_DETAILS : 0)
                | (prefs.contains("protect_hidden") ? HAS_PROTECT_HIDDEN : 0);
        long plan = RustMaintenanceRules.preferencePlan(j, g, android.os.Build.VERSION.SDK_INT, d,
                stored, kind, kind == LEGACY_NUMERIC_THEME ? com.alensw.b.l.b.a(oldTheme, 0) : 0);
        SharedPreferences.Editor writes = prefs.edit();
        if ((plan & MIGRATE_THEME) != 0) {
            writes.remove("bkgnd_theme").putInt("main_theme", (int) (plan >>> 32));
            if ((plan & ADD_AUTO_BLACK) != 0) writes.putBoolean("auto_black_bkgnd", true);
        }
        if ((plan & ADD_SPLIT_BAR) != 0) writes.putBoolean("split_bar", true);

        // Android model and comparator configuration must stay on the application side.
        q.a((prefs.getBoolean("include_video", true) ? 2 : 0) | 1, prefs);
        com.alensw.b.b.b.a(prefs.getBoolean("sort_logical", true));

        if ((plan & ADD_AUTO_HIDE) != 0) writes.putBoolean("auto_hide_navigate_bar", true);
        if ((plan & MIGRATE_CONTROLS) != 0) writes.putInt("show_controls", 3).remove("show_details");
        if ((plan & ADD_PROTECT_HIDDEN) != 0) writes.putBoolean("protect_hidden", true);
        if (plan != 0) com.alensw.b.l.b.a(writes);
    }

    public void a(android.app.Activity activity) {
        if (android.os.Build.VERSION.SDK_INT < 14) {
            this.startedActivities.incrementAndGet();
        }
    }

    public void a(Runnable runnable) {
        synchronized (this.deferredActivityCallbacks) {
            if (runnable != null) {
                if (!this.deferredActivityCallbacks.contains(runnable)) {
                    this.deferredActivityCallbacks.add(runnable);
                }
            }
        }
    }

    protected void b() {
        if (com.alensw.jni.PlatformCompat.hasStorage(this)) {
            applyHiddenDefault();
            r.startWriter();
            q.a();
        }
    }

    public void b(android.app.Activity activity) {
        if (android.os.Build.VERSION.SDK_INT >= 14 || this.startedActivities.decrementAndGet() != 0) {
            return;
        }
        d();
    }

    public void b(Runnable runnable) {
        synchronized (this.deferredActivityCallbacks) {
            this.deferredActivityCallbacks.remove(runnable);
        }
    }

    protected void c() {
        synchronized (this.deferredActivityCallbacks) {
            java.util.Iterator it = this.deferredActivityCallbacks.iterator();
            while (it.hasNext()) {
                ((Runnable) it.next()).run();
            }
        }
        x = false;
        y = "";
        if (s.c() || !b(false)) {
            return;
        }
        a((android.content.Context) this);
    }

    public void c(android.app.Activity activity) {
        if (android.os.Build.VERSION.SDK_INT >= 14 || this.resumedActivities.incrementAndGet() != 1) {
            return;
        }
        b();
    }

    protected void d() {
        if (q.quickpicAlbumHidden()) {
            q.quickpicAlbumHidden(false);
            o.a(false);
        }
        r.stopWriterWhenIdle();
        q.b();
        u.trimPreviewDiskCacheAsync();
    }

    public void d(android.app.Activity activity) {
        if (android.os.Build.VERSION.SDK_INT >= 14 || this.resumedActivities.decrementAndGet() != 0) {
            return;
        }
        c();
    }

    public int e() {
        try {
            android.content.pm.PackageInfo packageInfo = getPackageManager().getPackageInfo(getPackageName(), 64);
            k = packageInfo.versionCode;
            return com.alensw.b.l.b.a(packageInfo, G, H);
        } catch (Throwable th) {
            th.printStackTrace();
            return -1;
        }
    }

    public void e(android.app.Activity activity) {
        try {
            com.alensw.b.f.a.a(activity.getClass().getSimpleName());
            com.alensw.b.f.a.a(activity);
        } catch (Throwable th) {
        }
    }

    public void f(android.app.Activity activity) {
        try {
            com.alensw.b.f.a.b(activity.getClass().getSimpleName());
            com.alensw.b.f.a.b(activity);
        } catch (Throwable th) {
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        com.alensw.jni.MediaDates.configure(this);
        com.alensw.jni.DateSort.configure(this);
        com.alensw.jni.QuickPicExif.setCacheDirectory(getCacheDir());
        B = this;
        int iE = e();
        String strA = com.alensw.b.f.a.a(this, iE);
        try {
            j = f();
            g();
            initializePreferences();
            android.util.Log.d("QuickApp", "v=" + iE + ", heap=" + com.alensw.b.h.b.b + ", core=" + com.alensw.b.k.a.c + ", ch=" + strA);
        } catch (Throwable th) {
            android.util.Log.e("QuickApp", "init app: ", th);
            System.exit(0);
        }
        if (android.os.Build.VERSION.SDK_INT >= 14) {
            try {
                java.lang.reflect.Field declaredField = android.view.ViewConfiguration.class.getDeclaredField("sHasPermanentMenuKey");
                if (declaredField != null) {
                    declaredField.setAccessible(true);
                    declaredField.setBoolean(android.view.ViewConfiguration.get(this), false);
                }
            } catch (Exception e2) {
            }
            registerActivityLifecycleCallbacks(new io.github.jason840709.quickpic.ba(this));
        }
    }
}
