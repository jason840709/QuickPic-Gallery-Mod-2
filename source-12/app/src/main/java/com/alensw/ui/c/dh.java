package com.alensw.ui.c;

class dh implements com.alensw.b.d.g {
    final android.widget.TextView a;
    final com.alensw.ui.c.df b;

    dh(com.alensw.ui.c.df dfVar, android.widget.TextView textView) {
        this.b = dfVar;
        this.a = textView;
    }

    @Override
    public void a(com.alensw.b.d.c cVar) {
        if (cVar != null) {
            try {
                this.a.setText(cVar.a(com.alensw.ui.c.df.a(this.b)));
            } catch (java.lang.Throwable th) {
            }
        }
    }
}
