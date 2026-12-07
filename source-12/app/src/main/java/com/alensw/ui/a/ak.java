package com.alensw.ui.a;

import android.content.Context;
import android.content.DialogInterface;
import io.quickpic.eink.R;

class ak implements DialogInterface.OnClickListener {
    final Context a;
    final an b;
    final ae c;

    ak(ae browser, Context context, an onSelected) {
        c = browser;
        a = context;
        b = onSelected;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        f.a(a, R.string.new_folder, "", null, new al(this));
    }
}
