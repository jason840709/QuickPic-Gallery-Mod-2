package com.alensw.ui.a;

import android.content.DialogInterface;
import java.io.File;

class ai implements DialogInterface.OnClickListener {
    final an a;
    final ae b;

    ai(ae browser, an onSelected) {
        b = browser;
        a = onSelected;
    }

    @Override
    public void onClick(DialogInterface dialog, int which) {
        File chosen = b.c.getPath();
        if (chosen != null) a.a(chosen);
    }
}
