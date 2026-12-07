package com.alensw.ui.c;

class cs implements android.view.View.OnClickListener {
    final com.alensw.ui.c.bz a;

    cs(com.alensw.ui.c.bz bzVar) {
        this.a = bzVar;
    }

    @Override
    public void onClick(android.view.View view) {
        if (this.a.o) {
            this.a.b(new com.alensw.a.e(this.a.k.getPath(), 0));
        }
    }
}
