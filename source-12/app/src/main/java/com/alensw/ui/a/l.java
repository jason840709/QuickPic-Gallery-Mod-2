package com.alensw.ui.a;

import android.content.DialogInterface;

final class l implements DialogInterface.OnClickListener {
    final Runnable a;

    l(Runnable action) {
        a = action;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (a != null) a.run();
    }
}
