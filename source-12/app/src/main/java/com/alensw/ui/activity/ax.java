package com.alensw.ui.activity;

import android.R;
import android.view.View;

class ax implements View.OnClickListener {
    final ao a;

    ax(ao aoVar) {
        this.a = aoVar;
    }

    @Override
    public void onClick(View view) {
        int id = view.getId();
        view.setId(R.id.selectAll);
        this.a.onMenuItemSelected(0, com.alensw.b.g.l.a(view));
        view.setId(id);
    }
}
