package com.alensw.ui.activity;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.view.MenuItem;
import java.util.HashSet;
import java.util.List;

final class g implements MenuItem.OnMenuItemClickListener {
    final List a;
    final o b;
    final HashSet c;
    final Intent d;
    final Intent e;
    final SharedPreferences f;

    g(List list, o oVar, HashSet hashSet, Intent intent, Intent intent2, SharedPreferences sharedPreferences) {
        this.a = list;
        this.b = oVar;
        this.c = hashSet;
        this.d = intent;
        this.e = intent2;
        this.f = sharedPreferences;
    }

    @Override
    public boolean onMenuItemClick(MenuItem menuItem) {
        ResolveInfo resolveInfo = (ResolveInfo) this.a.get(menuItem.getItemId());
        this.b.onShareTargetSelected(this.c.contains(resolveInfo) ? this.d : this.e, resolveInfo);
        this.f.edit().putInt(resolveInfo.activityInfo.name, this.f.getInt(resolveInfo.activityInfo.name, 0) + 1).commit();
        return false;
    }
}
