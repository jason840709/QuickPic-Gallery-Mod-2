package com.alensw.ui.a;

import android.content.Context;
import android.view.View;
import android.widget.ArrayAdapter;
import com.alensw.ui.view.TitleView;

final class p implements View.OnClickListener {
    final Context a;
    final int b;
    final ArrayAdapter<CharSequence> c;
    final TitleView d;

    p(Context context, int title, ArrayAdapter<CharSequence> options, TitleView selected) {
        a = context;
        b = title;
        c = options;
        d = selected;
    }

    @Override
    public void onClick(View view) {
        f.a(f.a(a, b, c, new q(this)));
    }
}
