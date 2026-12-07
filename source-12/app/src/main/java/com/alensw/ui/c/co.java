package com.alensw.ui.c;

class co implements com.alensw.ui.a.s {
    final com.alensw.ui.c.bz a;

    co(com.alensw.ui.c.bz bzVar) {
        this.a = bzVar;
    }

    @Override
    public void onTextConfirmed(java.lang.String str) {
        java.lang.String strA = com.alensw.b.l.b.a(str.trim(), '.');
        if (strA.length() == 0) {
            return;
        }
        this.a.b(new java.io.File(this.a.z, strA));
    }
}
