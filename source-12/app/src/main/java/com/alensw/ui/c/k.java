package com.alensw.ui.c;

class k implements java.lang.Runnable {
    final java.lang.Object a;
    final com.alensw.ui.c.j b;

    k(com.alensw.ui.c.j jVar, java.lang.Object obj) {
        this.b = jVar;
        this.a = obj;
    }

    @Override
    public void run() {
        if (this.a instanceof java.lang.String) {
            android.widget.Toast.makeText(this.b.f.C, (java.lang.String) this.a, 1).show();
        } else {
            android.widget.Toast.makeText(this.b.f.C, ((java.lang.Integer) this.a).intValue(), 1).show();
        }
    }
}
