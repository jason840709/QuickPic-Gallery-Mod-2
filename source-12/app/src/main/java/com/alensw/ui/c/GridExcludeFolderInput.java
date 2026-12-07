package com.alensw.ui.c;

import com.alensw.ui.a.s;

import io.github.jason840709.quickpic.QuickApp;
import io.quickpic.eink.R;

/** Adds a folder to the exclude list and returns from the grid. */
class GridExcludeFolderInput implements s {
    final ThumbnailGridController controller;

    GridExcludeFolderInput(ThumbnailGridController grid) {
        this.controller = grid;
    }

    @Override
    public void onTextConfirmed(String path) {
        com.alensw.a.e excluded = new com.alensw.a.e(path, -1);
        com.alensw.a.o.a(this.controller.C).a(excluded);
        QuickApp.o.e(excluded);
        com.alensw.ui.a.f.a(this.controller.C, 17039380, (CharSequence) this.controller.g(R.string.excluded_tips));
        this.controller.E();
    }
}
