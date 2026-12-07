package com.alensw.ui.a;

import android.content.DialogInterface;
import android.widget.EditText;

final class i implements DialogInterface.OnClickListener {
    final EditText a;
    final EditText b;
    final t c;

    i(EditText width, EditText height, t onSize) {
        a = width;
        b = height;
        c = onSize;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (which != DialogInterface.BUTTON_POSITIVE) return;
        int width = com.alensw.b.l.b.a(a.getText().toString(), 0);
        int height = com.alensw.b.l.b.a(b.getText().toString(), 0);
        c.a(width, height);
    }
}
