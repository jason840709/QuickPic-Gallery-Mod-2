package com.alensw.ui.activity;

import android.os.Build;
import android.view.ActionMode;
import android.view.Menu;
import android.view.MenuItem;

class au implements ActionMode.Callback {
    final ao a;

    au(ao aoVar) {
        this.a = aoVar;
    }

    @Override
    public boolean onActionItemClicked(ActionMode actionMode, MenuItem menuItem) {
        return this.a.onOptionsItemSelected(menuItem);
    }

    @Override
    public boolean onCreateActionMode(ActionMode actionMode, Menu menu) {
        if (Build.VERSION.SDK_INT < 21) {
            this.a.i();
        }
        return this.a.c(menu);
    }

    @Override
    public void onDestroyActionMode(ActionMode actionMode) {
        this.a.onSelectionModeDestroyed(actionMode);
    }

    @Override
    public boolean onPrepareActionMode(ActionMode actionMode, Menu menu) {
        return this.a.d(menu);
    }
}
