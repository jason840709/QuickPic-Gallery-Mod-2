package com.alensw.ui.a;

import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import java.util.List;

final class o extends ArrayAdapter<CharSequence> {
    o(Context context, int layout, List<CharSequence> options) {
        super(context, layout, options);
    }

    @Override
    public View getDropDownView(int position, View recycled, ViewGroup parent) {
        View row = super.getDropDownView(position, recycled, parent);
        if (row instanceof TextView) ((TextView) row).setSingleLine(false);
        return row;
    }
}
