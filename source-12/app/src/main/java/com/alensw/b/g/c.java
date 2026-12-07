package com.alensw.b.g;

import android.app.Activity;

/** Dispatch the selected popup row to its listener, then to the activity. */
class c implements j {
    final b a;
    c(b menu) { a = menu; }
    @Override public void a(l item, int position) {
        if (!item.c() && a.d instanceof Activity) ((Activity)a.d).onMenuItemSelected(0, item);
    }
}
