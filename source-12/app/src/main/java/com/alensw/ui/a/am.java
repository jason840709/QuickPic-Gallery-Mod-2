package com.alensw.ui.a;

import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.TextView;
import java.io.File;

/** Renders one folder-browser row. Non-writable folders use half alpha. */
class am extends BaseAdapter {
    final ae a;

    am(ae browser) {
        a = browser;
    }

    @Override
    public int getCount() {
        return a.k.h.size();
    }

    @Override
    public Object getItem(int position) {
        return a.k.h.get(position);
    }

    @Override
    public long getItemId(int position) {
        return 0L;
    }

    @Override
    public View getView(int position, View recycled, ViewGroup parent) {
        TextView title;
        if (recycled == null) {
            title = new TextView(a.a, null, android.R.attr.textAppearanceMedium);
            title.setCompoundDrawablePadding(a.j);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            title.setMinimumHeight(a.i);
            title.setPadding(a.j, a.j, a.j, a.j);
            title.setSingleLine(true);
            title.setTextSize(18f);
        } else {
            title = (TextView) recycled;
        }
        File folder = (File) getItem(position);
        int alpha = folder.canWrite() ? 0xff000000 : 0x80000000;
        title.setTextColor(alpha | (title.getTextColors().getDefaultColor() & 0x00ffffff));
        title.setText(folder == a.l ? ".." : folder.getName());
        title.setCompoundDrawablesWithIntrinsicBounds(a.e, null, null, null);
        return title;
    }
}
