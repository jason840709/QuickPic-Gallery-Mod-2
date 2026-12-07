package com.alensw.ui.a;

import android.view.View;
import android.widget.AdapterView;
import java.io.File;

class ah implements AdapterView.OnItemClickListener {
    final ae a;

    ah(ae browser) {
        a = browser;
    }

    @Override
    public void onItemClick(AdapterView<?> list, View row, int position, long id) {
        a.c.setPath((File) a.k.h.get(position));
        a.a(a.c.getPath());
    }
}
