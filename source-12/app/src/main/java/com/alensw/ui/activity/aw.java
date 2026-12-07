package com.alensw.ui.activity;

import android.view.View;

class aw implements View.OnClickListener {
    final ao a;

    aw(ao aoVar) {
        this.a = aoVar;
    }

    @Override
    public void onClick(View view) {
        if (this.a.q()) {
            this.a.d(false);
        }
    }
}
