package com.alensw.ui.activity;

import android.view.View;

class ay implements View.OnSystemUiVisibilityChangeListener {
    final ao a;

    ay(ao aoVar) {
        this.a = aoVar;
    }

    @Override
    public void onSystemUiVisibilityChange(int i) {
        this.a.d(i);
    }
}
