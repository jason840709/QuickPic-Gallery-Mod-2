package com.alensw.ui.a;

import android.app.AlertDialog;
import android.content.Context;
import android.content.DialogInterface;

final class g implements DialogInterface.OnShowListener {
    final Context a;
    final AlertDialog b;

    g(Context context, AlertDialog dialog) {
        a = context;
        b = dialog;
    }

    @Override
    public void onShow(DialogInterface shown) {
        u.a(a, b);
    }
}
