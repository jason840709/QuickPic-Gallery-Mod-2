package com.alensw.ui.c;

class cm implements com.alensw.ui.a.s {
    final com.alensw.a.e a;
    final com.alensw.ui.c.bz b;

    cm(com.alensw.ui.c.bz bzVar, com.alensw.a.e eVar) {
        this.b = bzVar;
        this.a = eVar;
    }

    @Override
    public void onTextConfirmed(java.lang.String str) {
        java.lang.String strG = com.alensw.b.l.b.g(com.alensw.b.l.b.a(str.trim(), '.'));
        if (strG.length() == 0 || this.a.getName().equals(strG)) {
            return;
        }
        int iA = this.b.l.a(this.b.l.a(this.a), strG);
        if (iA == -1) {
            this.b.a(this.a.getPath());
            return;
        }
        com.alensw.a.e eVarB = this.b.l.b(iA);
        if (this.b.C.q()) {
            this.b.A.clear();
            this.b.A.add(eVarB);
        }
        this.b.j.requestLayout();
        this.b.d(eVarB);
        new com.alensw.ui.c.cn(this, this.b.C, this.b.g(io.quickpic.eink.R.string.running_wait), 0).c();
    }
}
