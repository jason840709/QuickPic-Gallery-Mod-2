package com.alensw.ui.a;

import android.content.DialogInterface;

class aj implements DialogInterface.OnClickListener {
    final ae a;

    aj(ae browser) {
        a = browser;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        // The framework dismisses the folder browser without a result.
    }
}
