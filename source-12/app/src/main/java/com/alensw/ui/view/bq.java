package com.alensw.ui.view;

import android.graphics.drawable.Drawable;

class bq implements Drawable.Callback {
    final com.alensw.ui.view.bp a;

    bq(com.alensw.ui.view.bp bpVar) {
        this.a = bpVar;
    }

    @Override
    public void invalidateDrawable(Drawable drawable) {
        this.a.invalidate();
    }

    @Override
    public void scheduleDrawable(Drawable drawable, Runnable runnable, long j) {
    }

    @Override
    public void unscheduleDrawable(Drawable drawable, Runnable runnable) {
    }
}
