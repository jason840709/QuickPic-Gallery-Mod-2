package com.alensw.ui.activity;

import android.R;
import android.app.Activity;
import android.view.View;

final class ar implements View.OnClickListener {
    final Activity a;

    ar(Activity activity) {
        this.a = activity;
    }

    @Override
    public void onClick(View view) {
        this.a.onMenuItemSelected(0, new com.alensw.b.g.l(null, view.getContext(), 0, R.id.home, null));
    }
}
