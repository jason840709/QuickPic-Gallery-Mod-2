package com.alensw.ui.activity;

import android.view.View;

class ap implements View.OnClickListener {
    final ao a;

    ap(ao aoVar) {
        this.a = aoVar;
    }

    @Override
    public void onClick(View view) {
        this.a.onMenuItemSelected(0, com.alensw.b.g.l.a(view));
    }
}
