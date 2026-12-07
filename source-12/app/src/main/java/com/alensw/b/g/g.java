package com.alensw.b.g;

import android.view.View;
import android.widget.AdapterView;
import android.widget.PopupWindow;

/** Earlier Android popup presenter reanchors after a submenu selection. */
final class g implements AdapterView.OnItemClickListener {
    final a a;
    final PopupWindow b;
    final View c;
    final int d, e;
    final j f;
    g(a rows, PopupWindow window, View anchor, int padding, int maxHeight, j select) {
        a = rows;
        b = window;
        c = anchor;
        d = padding;
        e = maxHeight;
        f = select;
    }
    @Override public void onItemClick(AdapterView<?> parent, View row, int position, long id) {
        l item = (l)a.getItem(position);
        if (!item.isEnabled()) return;
        if (b.isShowing()) b.dismiss();
        if (item.hasSubMenu()) {
            a.a((m)item.getSubMenu());
            a.notifyDataSetChanged();
            com.alensw.b.g.b.a(b, c, a.a()[0] + 2 * d, e);
        } else f.a(item, position);
    }
}
