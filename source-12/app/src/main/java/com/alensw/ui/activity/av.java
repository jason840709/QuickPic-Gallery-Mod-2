package com.alensw.ui.activity;

import android.view.Menu;
import com.alensw.ui.view.TitleBar;
import com.alensw.ui.view.cb;

class av implements cb {
    final ao a;

    av(ao aoVar) {
        this.a = aoVar;
    }

    @Override
    public boolean a(TitleBar titleBar, Menu menu) {
        return this.a.c(menu);
    }

    @Override
    public boolean b(TitleBar titleBar, Menu menu) {
        titleBar.a(menu);
        return this.a.d(menu);
    }
}
