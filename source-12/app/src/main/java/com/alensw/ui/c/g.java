package com.alensw.ui.c;

class g implements com.alensw.ui.a.s {
    final java.lang.String a;
    final com.alensw.a.e b;
    final int c;
    final com.alensw.ui.c.o d;
    final com.alensw.ui.c.a e;

    g(com.alensw.ui.c.a aVar, java.lang.String str, com.alensw.a.e eVar, int i, com.alensw.ui.c.o oVar) {
        this.e = aVar;
        this.a = str;
        this.b = eVar;
        this.c = i;
        this.d = oVar;
    }

    @Override
    public void onTextConfirmed(java.lang.String str) {
        java.lang.String strG = com.alensw.b.l.b.g(com.alensw.b.l.b.a(str.trim(), '.'));
        if (strG.length() == 0 || this.a.equals(strG)) {
            return;
        }
        java.lang.String strB = this.b.b(this.c);
        char cF = this.b.f(this.c);
        int iA = this.b.a(this.c, strG);
        if (iA == -1) {
            this.e.a(strB);
            return;
        }
        java.lang.String strB2 = this.b.b(iA);
        io.github.jason840709.quickpic.QuickApp.s.a(strB, cF, false);
        io.github.jason840709.quickpic.QuickApp.s.f(strB2);
        io.github.jason840709.quickpic.QuickApp.o.a(this.b, iA < 4);
        io.github.jason840709.quickpic.QuickApp.r.invalidatePath(strB);
        this.d.onRenameCompleted(strB, strB2, iA);
    }
}
