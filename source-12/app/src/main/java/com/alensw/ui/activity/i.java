package com.alensw.ui.activity;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.net.Uri;

final class i implements o {
    final String a;
    final String b;
    final String c;
    final Context d;

    i(String str, String str2, String str3, Context context) {
        this.a = str;
        this.b = str2;
        this.c = str3;
        this.d = context;
    }

    @Override
    public void onShareTargetSelected(Intent intent, ResolveInfo resolveInfo) {
        String str = resolveInfo.activityInfo.packageName;
        if ("com.google.android.apps.maps".equals(str)) {
            intent.setData(Uri.parse(this.a));
        } else if (str.startsWith("com.google.")) {
            intent.setData(Uri.parse(this.b + "&q=" + this.c));
        }
        com.alensw.ui.activity.a.a(this.d, intent, resolveInfo);
    }
}
