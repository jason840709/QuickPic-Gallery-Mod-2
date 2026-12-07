package com.alensw.ui.a;

import android.view.View;
import android.widget.EditText;
import android.text.InputType;

final class v implements View.OnLongClickListener {
    @Override
    public boolean onLongClick(View view) {
        EditText input = (EditText) view;
        if ((input.getInputType() & InputType.TYPE_TEXT_VARIATION_PASSWORD) == 0) {
            w listener = new w(this, input);
            com.alensw.b.g.b menu = new com.alensw.b.g.b(input.getContext());
            menu.add(0, android.R.id.copy, 0, android.R.string.copy);
            menu.add(0, android.R.id.cut, 0, android.R.string.cut);
            menu.add(0, android.R.id.paste, 0, android.R.string.paste);
            menu.add(0, android.R.id.selectAll, 0, android.R.string.selectAll);
            for (int index = menu.size() - 1; index >= 0; index--) {
                menu.getItem(index).setOnMenuItemClickListener(listener);
            }
            menu.a(input);
        }
        return true;
    }
}
