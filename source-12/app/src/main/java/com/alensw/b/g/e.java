package com.alensw.b.g;

import android.content.Context;
import android.content.DialogInterface;

final class e implements DialogInterface.OnClickListener {
    final a a;
    final Context b;
    final j c;
    e(a rows, Context context, j select) { a = rows; b = context; c = select; }
    @Override public void onClick(DialogInterface dialog, int position) {
        l item = (l)a.getItem(position);
        if (!item.isEnabled()) return;
        if (item.hasSubMenu()) {
            a.a((m)item.getSubMenu());
            com.alensw.b.g.b.a(b, a, item.getTitle(), c);
        } else c.a(item, position);
    }
}
