package com.alensw.b.g;

import android.view.View;
import android.widget.AdapterView;
import android.widget.ListPopupWindow;

/** Keep the anchored window open while replacing its rows with a submenu. */
final class f implements AdapterView.OnItemClickListener {
    final a a;
    final ListPopupWindow b;
    final int[] c;
    final int d;
    final j e;
    f(a rows, ListPopupWindow popup, int[] initialSize, int maxHeight, j select) {
        a = rows;
        b = popup;
        c = initialSize;
        d = maxHeight;
        e = select;
    }
    @Override public void onItemClick(AdapterView<?> parent, View row, int position, long id) {
        l item = (l)a.getItem(position);
        if (!item.isEnabled()) return;
        if (item.hasSubMenu()) {
            a.a((m)item.getSubMenu());
            a.notifyDataSetChanged();
            int[] size = a.a();
            b.setContentWidth(Math.max(c[0], size[0]));
            if (size[1] > d) b.setHeight(d);
        } else {
            if (b.isShowing()) b.dismiss();
            e.a(item, position);
        }
    }
}
