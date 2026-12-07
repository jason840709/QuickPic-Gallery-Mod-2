package com.alensw.ui.activity;

import android.app.Activity;
import android.content.DialogInterface;
import android.content.Intent;

class t implements DialogInterface.OnClickListener {
    final p a;

    t(p pVar) {
        this.a = pVar;
    }

    @Override
    public void onClick(DialogInterface dialogInterface, int i) {
        Intent intent = new Intent("android.intent.action.OPEN_DOCUMENT_TREE");
        intent.putExtra("android.content.extra.SHOW_ADVANCED", true);
        com.alensw.ui.activity.a.a((Activity) this.a, intent, 4);
    }
}
