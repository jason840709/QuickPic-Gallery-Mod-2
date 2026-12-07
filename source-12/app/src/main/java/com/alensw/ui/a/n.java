package com.alensw.ui.a;

import android.content.DialogInterface;
import android.widget.EditText;

final class n implements DialogInterface.OnClickListener {
    final s a;
    final EditText b;

    n(s onConfirm, EditText input) {
        a = onConfirm;
        b = input;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        if (which == DialogInterface.BUTTON_POSITIVE) a.onTextConfirmed(b.getText().toString());
    }
}
