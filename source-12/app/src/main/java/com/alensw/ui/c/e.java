package com.alensw.ui.c;

class e implements com.alensw.ui.a.s {
    final java.lang.String a;
    final com.alensw.ui.c.a b;

    e(com.alensw.ui.c.a aVar, java.lang.String str) {
        this.b = aVar;
        this.a = str;
    }

    @Override
    public void onTextConfirmed(java.lang.String str) {
        if (str.length() > 0) {
            this.b.C.a(com.alensw.ui.c.dc.class, com.alensw.ui.c.dc.a(this.b.C, str, this.a), (android.os.Bundle) null);
            com.alensw.ui.c.a.e(str);
        }
    }
}
