package com.alensw.ui.activity;

import android.view.MenuItem;
import io.quickpic.eink.R;

final class k implements MenuItem.OnMenuItemClickListener {
    final Runnable a;

    k(Runnable runnable) {
        this.a = runnable;
    }

    @Override
    public boolean onMenuItemClick(MenuItem menuItem) {
        if (menuItem.getItemId() != R.id.delete) {
            return true;
        }
        this.a.run();
        return true;
    }
}
