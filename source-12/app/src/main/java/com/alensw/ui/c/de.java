package com.alensw.ui.c;

class de implements java.lang.Runnable {
    final com.alensw.ui.c.dd a;

    de(com.alensw.ui.c.dd ddVar) {
        this.a = ddVar;
    }

    @Override
    public void run() {
        if (this.a.a.H != 0) {
            this.a.a.c(false);
            if (this.a.a.currentFolder.n()) {
                this.a.a.imageGrid.setEmptyText(this.a.a.g(io.quickpic.eink.R.string.no_picture_in_album));
            } else {
                this.a.a.updateTitleAndCount();
            }
        }
    }
}
