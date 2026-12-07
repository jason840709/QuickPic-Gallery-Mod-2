package com.alensw.ui.a;

import android.content.DialogInterface;

final class m implements DialogInterface.OnCancelListener {
    final Runnable a;

    m(Runnable cancelled) {
        a = cancelled;
    }

    @Override
    public void onCancel(DialogInterface dialog) {
        if (a != null) a.run();
    }
}
