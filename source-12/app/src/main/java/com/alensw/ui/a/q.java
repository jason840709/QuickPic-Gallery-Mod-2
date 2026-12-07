package com.alensw.ui.a;

import android.content.DialogInterface;

class q implements DialogInterface.OnClickListener {
    final p a;

    q(p picker) {
        a = picker;
    }

    @Override
    public void onClick(DialogInterface dialog, int position) {
        a.d.setText(a.c.getItem(position));
    }
}
