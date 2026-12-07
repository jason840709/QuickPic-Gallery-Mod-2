package com.alensw.ui.c;

class cq implements com.alensw.b.g.k {
    final com.alensw.ui.c.bz a;

    cq(com.alensw.ui.c.bz bzVar) {
        this.a = bzVar;
    }

    @Override
    public boolean populateMenu(android.view.Menu menu, android.view.View view) {
        com.alensw.b.g.b.a(this.a.C, io.quickpic.eink.R.menu.browse, menu);
        menu.setGroupCheckable(io.quickpic.eink.R.id.browse_mode, true, true);
        int i = 0;
        switch (this.a.s) {
            case 0:
                i = io.quickpic.eink.R.id.browse_default;
                break;
            case 1:
                i = io.quickpic.eink.R.id.browse_stack;
                break;
            case 2:
                i = io.quickpic.eink.R.id.browse_list;
                break;
            case 3:
                i = io.quickpic.eink.R.id.browse_grid;
                break;
        }
        if (i != 0) {
            menu.findItem(i).setChecked(true);
        }
        menu.findItem(io.quickpic.eink.R.id.browse_explorer).setChecked(this.a.o);
        return true;
    }
}
