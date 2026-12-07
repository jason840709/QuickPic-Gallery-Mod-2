package com.alensw.ui.c;
/** Builds the album grid/list chooser, removes unsupported display modes and checks the current browse mode. */
class AlbumBrowseModeMenu implements com.alensw.b.g.k {
    final com.alensw.ui.c.AlbumListController controller;

    AlbumBrowseModeMenu(com.alensw.ui.c.AlbumListController controller) {
        this.controller = controller;
    }

    @Override
    public boolean populateMenu(android.view.Menu menu, android.view.View view) {
        com.alensw.b.g.b.a(this.controller.C, io.quickpic.eink.R.menu.browse, menu);
        menu.setGroupCheckable(io.quickpic.eink.R.id.browse_mode, true, true);
        menu.removeItem(io.quickpic.eink.R.id.browse_default);
        menu.removeItem(io.quickpic.eink.R.id.browse_stack);
        menu.removeItem(io.quickpic.eink.R.id.browse_explorer);
        int checkedItemId = 0;
        switch (this.controller.browseMode) {
            case 0:
                checkedItemId = io.quickpic.eink.R.id.browse_grid;
                break;
            case 2:
                checkedItemId = io.quickpic.eink.R.id.browse_list;
                break;
        }
        if (checkedItemId != 0) {
            menu.findItem(checkedItemId).setChecked(true);
        }
        return true;
    }
}
