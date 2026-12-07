package com.alensw.ui.activity;

import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;

final class h implements o {
    final Context a;

    h(Context context) {
        this.a = context;
    }

    @Override
    public void onShareTargetSelected(Intent intent, ResolveInfo resolveInfo) {
        intent.setAction(null);
        com.alensw.ui.activity.a.a(this.a, intent, resolveInfo);
        com.alensw.b.f.a.a(this.a, com.alensw.b.f.b.l);
    }
}
