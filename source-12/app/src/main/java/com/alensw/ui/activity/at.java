package com.alensw.ui.activity;

import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;

class at implements ViewTreeObserver.OnGlobalLayoutListener {
    final View a;
    final ao b;

    at(ao aoVar, View view) {
        this.b = aoVar;
        this.a = view;
    }

    @Override
    public void onGlobalLayout() {
        View viewB = ao.b((ViewGroup) this.a);
        if (viewB instanceof ImageView) {
            this.a.getViewTreeObserver().removeGlobalOnLayoutListener(this);
            ao.a(viewB, this.b.X);
        }
    }
}
