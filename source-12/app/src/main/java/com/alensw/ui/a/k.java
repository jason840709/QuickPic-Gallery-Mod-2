package com.alensw.ui.a;

import android.content.DialogInterface;

final class k implements DialogInterface.OnClickListener {
    final Runnable a;

    k(Runnable action) {
        a = action;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (a != null) a.run();
    }
}
