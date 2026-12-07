package com.alensw.ui.c;

import android.view.Menu;
import android.view.View;

import io.quickpic.eink.R;

/** Builds the grid and list display-mode menu. */
class GridBrowseModeMenu implements com.alensw.b.g.k {
    final ThumbnailGridController controller;

    GridBrowseModeMenu(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public boolean populateMenu(Menu menu, View view) {
        com.alensw.b.g.b.a(this.controller.C, R.menu.browse, menu);
        menu.setGroupCheckable(R.id.browse_mode, true, true);
        menu.removeItem(R.id.browse_default);
        menu.removeItem(R.id.browse_stack);
        menu.removeItem(R.id.browse_explorer);
        int checked = 0;
        switch (this.controller.browseMode) {
            case 0:
                checked = R.id.browse_grid;
                break;
            case 2:
                checked = R.id.browse_list;
                break;
        }
        if (checked != 0) {
            menu.findItem(checked).setChecked(true);
        }
        return true;
    }
}
