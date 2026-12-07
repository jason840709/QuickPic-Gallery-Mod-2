package com.alensw.ui.c;

class dm implements com.alensw.ui.activity.o {
    final android.net.Uri a;
    final com.alensw.ui.c.df b;

    dm(com.alensw.ui.c.df dfVar, android.net.Uri uri) {
        this.b = dfVar;
        this.a = uri;
    }

    @Override
    public void onShareTargetSelected(android.content.Intent intent, android.content.pm.ResolveInfo resolveInfo) {
        if (android.os.Build.VERSION.SDK_INT < 19 || !"android.service.wallpaper.CROP_AND_SET_WALLPAPER".equals(intent.getAction())) {
            com.alensw.ui.activity.a.a(com.alensw.ui.c.df.a(this.b), intent, resolveInfo);
            return;
        }
        try {
            com.alensw.ui.activity.a.a(com.alensw.ui.c.df.a(this.b), android.app.WallpaperManager.getInstance(com.alensw.ui.c.df.a(this.b)).getCropAndSetWallpaperIntent(this.a));
        } catch (java.lang.Throwable th) {
        }
    }
}
