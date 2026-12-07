package com.alensw.ui.a;

import android.content.DialogInterface;

class ap implements DialogInterface.OnClickListener {
    final ao a;

    ap(ao progress) {
        a = progress;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        dialog.cancel();
    }
}
