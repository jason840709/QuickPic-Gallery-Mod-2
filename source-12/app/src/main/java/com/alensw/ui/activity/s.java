package com.alensw.ui.activity;

import android.content.DialogInterface;

class s implements DialogInterface.OnClickListener {
    final p a;

    s(p pVar) {
        this.a = pVar;
    }

    @Override
    public void onClick(DialogInterface dialogInterface, int i) {
        com.alensw.ui.activity.a.a(this.a, (String) null, "http://www.google.com/search?q=Android+4.4+External+SD+Card");
    }
}
