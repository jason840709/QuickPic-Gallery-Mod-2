package com.alensw.ui.c;

class l extends com.alensw.ui.a.ao {
    final java.lang.String a;
    final com.alensw.ui.c.a b;

    l(com.alensw.ui.c.a aVar, android.app.Activity activity, java.lang.String str, int i, java.lang.String str2) {
        super(activity, str, i);
        this.b = aVar;
        this.a = str2;
    }

    @Override
    protected void runInBackground() {
        if (io.github.jason840709.quickpic.QuickApp.s.e(this.a) == 0) {
            io.github.jason840709.quickpic.QuickApp.b(true);
        }
    }
}
