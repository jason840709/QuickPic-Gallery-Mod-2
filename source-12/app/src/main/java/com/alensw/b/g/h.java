package com.alensw.b.g;

import android.view.KeyEvent;
import android.view.View;
import android.widget.PopupWindow;

final class h implements View.OnKeyListener {
    final PopupWindow a;
    h(PopupWindow popup) { a = popup; }
    @Override public boolean onKey(View view, int code, KeyEvent event) {
        if (code != KeyEvent.KEYCODE_MENU || event.getAction() != KeyEvent.ACTION_UP) return false;
        a.dismiss();
        return true;
    }
}
