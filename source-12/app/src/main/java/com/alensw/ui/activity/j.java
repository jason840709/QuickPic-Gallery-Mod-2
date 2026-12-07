package com.alensw.ui.activity;

import android.content.Context;
import com.alensw.ui.a.x;

final class j implements Runnable {
    final Context a;
    final Runnable b;

    j(Context context, Runnable runnable) {
        this.a = context;
        this.b = runnable;
    }

    @Override
    public void run() {
        x.a(this.a, "protect_delete", this.b, null);
    }
}
