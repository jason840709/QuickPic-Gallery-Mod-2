package com.alensw.ui.a;

import android.view.MenuItem;
import android.widget.EditText;

class w implements MenuItem.OnMenuItemClickListener {
    final EditText a;
    final v b;

    w(v menuOwner, EditText input) {
        b = menuOwner;
        a = input;
    }

    @Override
    public boolean onMenuItemClick(MenuItem item) {
        return a.onTextContextMenuItem(item.getItemId());
    }
}
